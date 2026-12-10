"""Exercise the report redesign on existing emulator data without editing records."""
from pathlib import Path
import re
import time
from today_ui import adb, tree, tap, click, OUT


def seek(label, prefix=False):
    for attempt in range(14):
        root = tree()
        for node in root.iter('node'):
            text = node.get('text', '')
            if text.startswith(label) if prefix else text == label:
                return node
        if attempt == 0:
            adb('shell', 'input swipe 210 300 210 850 80')
        else:
            adb('shell', 'input swipe 210 780 210 340 200')
    raise AssertionError('Missing control: ' + label)


def ready():
    for _ in range(12):
        root = tree()
        if any(n.get('content-desc', '').startswith('报告 PDF 第 ') for n in root.iter('node')):
            return root
        time.sleep(.3)
    raise AssertionError('PDF preview did not render')


def set_picker(label, value):
    pickers = [n for n in tree().iter('node') if n.get('class') == 'android.widget.NumberPicker']
    picker = pickers[0 if label == '年份' else 1]
    field = next(n for n in picker.iter('node') if n.get('class') == 'android.widget.EditText')
    tap(field)
    adb('shell', 'input keycombination 113 29; input text ' + str(value))


def run():
    adb('shell', 'am start -W -n com.zuozuo.diary/.MainActivity')
    click('报告')
    first = [n.get('text', '') for n in tree().iter('node')]
    assert '体重变化' in first and ('每周报告' not in first or first.index('体重变化') < first.index('每周报告')), 'Weight charts lead the report'
    tap(seek('每月报告'))
    click('报告')
    seen = []
    last = None
    for _ in range(10):
        current = [n.get('text', '') for n in tree().iter('node')]
        seen.extend(current)
        if current == last:
            break
        last = current
        adb('shell', 'input swipe 210 780 210 340 200')
    text = '\n'.join(seen)
    assert '查看每日目标与热量差额' not in text and '每周投喂趋势' not in text
    assert all(label not in text for label in ('已知摄入热量：', '已知投喂热量：', '摄入热量已计算'))
    assert '选择月份：' in text and '选择年份：' in text
    assert all(t in text for t in ('驱虫\n', '就医\n', '用药\n', '状态\n', '健康事件时间线'))
    assert '导出本期 PDF 报告' not in text
    month_label = seek('选择月份：', True).get('text')
    year, month = map(int, re.findall(r'\d+', month_label))
    year_label = seek('选择年份：', True).get('text')
    tap(seek('选择月份：', True))
    pickers = [n for n in tree().iter('node') if n.get('class') == 'android.widget.NumberPicker']
    assert len(pickers) == 2
    set_picker('年份', year - 1)
    set_picker('月份', 2)
    click('确定')
    print('PASS month selection and independent year', flush=True)
    assert seek('选择月份：', True).get('text') == f'选择月份：{year-1} 年 2 月'
    assert seek('选择年份：', True).get('text') == year_label
    tap(seek('选择月份：', True))
    set_picker('年份', year)
    set_picker('月份', month)
    click('确定')
    tap(seek('选择年份：', True))
    assert len([n for n in tree().iter('node') if n.get('class') == 'android.widget.NumberPicker']) == 1
    current_year = int(re.findall(r'\d+', year_label)[0])
    set_picker('年份', current_year - 1)
    click('确定')
    print('PASS year selection and independent month', flush=True)
    assert seek('选择年份：', True).get('text') == f'选择年份：{current_year-1} 年'
    assert seek('选择月份：', True).get('text') == month_label
    tap(seek('选择年份：', True))
    set_picker('年份', current_year)
    click('确定')
    tap(seek('预览本期报告'))
    click('预览报告')
    root = ready()
    print('PASS PDF preview rendered', flush=True)
    assert any(n.get('text') == '下载 PDF' and n.get('enabled') == 'true' for n in root.iter('node'))
    OUT.joinpath('report-pdf-preview.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    while True:
        root = ready()
        next_page = next(n for n in root.iter('node') if n.get('text') == '下一页')
        if next_page.get('enabled') != 'true':
            break
        tap(next_page)
    OUT.joinpath('report-weight-preview.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    click('下载 PDF')
    finish_download()
    print('PASS: compact care, removed sections, month/year selectors, real PDF preview, chart pages and saved PDF')


def finish_download():
    for _ in range(12):
        root = tree()
        if any('documentsui' in n.get('package', '') for n in root.iter('node')):
            break
        time.sleep(.3)
    else:
        raise AssertionError('Download opens system save picker')
    filename = next(n for n in root.iter('node') if n.get('class') == 'android.widget.EditText')
    tap(filename)
    name = 'zuozuo-report-' + str(int(time.time())) + '.pdf'
    adb('shell', 'input keycombination 113 29; input text ' + name + '; input keyevent 4')
    click('SAVE')
    ready()
    pdf = adb('exec-out', 'cat /sdcard/Download/' + name)
    assert pdf.startswith(b'%PDF')
    OUT.joinpath('report-redesign.pdf').write_bytes(pdf)
    import pymupdf
    import unicodedata
    doc = pymupdf.open(stream=pdf, filetype='pdf')
    pdf_text = unicodedata.normalize('NFKC', ''.join(page.get_text() for page in doc))
    assert '热量差额' not in pdf_text and '全年体重' in pdf_text and '月体重' in pdf_text
    click('关闭预览')
    print('PASS PDF saved with both chart series and without removed targets', flush=True)


if __name__ == '__main__':
    run()
