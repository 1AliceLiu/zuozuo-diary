"""Check compact records controls using the existing emulator data; no diary writes."""
import re
from today_ui import adb, tree, tap, click, OUT


def find(text):
    return next(n for n in tree().iter('node') if n.get('text', '').strip() == text or n.get('content-desc') == text)


def toggle():
    tap(next(n for n in tree().iter('node') if n.get('text', '').startswith(('筛选', '收起筛选'))))


def run():
    adb('shell', 'am start -W -n com.zuozuo.diary/.MainActivity -f 0x04000000')
    click('记录')
    if any(n.get('text', '').startswith('收起筛选') for n in tree().iter('node')):
        toggle()
    root = tree()
    assert not any(n.get('text') == '记录类型' for n in root.iter('node'))
    search = next(n for n in root.iter('node') if n.get('class') == 'android.widget.EditText')
    tap(search)
    adb('shell', 'input keycombination 113 29; input text NoSuchDiaryRecord927')
    click('搜索')
    find('没有找到符合条件的记录。')
    toggle()
    click('清除筛选')
    find('记录类型')
    tap(next(n for n in tree().iter('node') if n.get('content-desc') == '记录类型'))
    click('体重')
    toggle()
    find('筛选（1）')
    toggle()
    start = list(map(int, re.findall(r'\d+', find('起始日期：不限').get('bounds'))))
    end = list(map(int, re.findall(r'\d+', find('结束日期：不限').get('bounds'))))
    assert start[1] == end[1] and start[2] < end[0], 'Dates must sit side by side'
    click('起始日期：不限')
    tap(next(n for n in tree().iter('node') if n.get('resource-id') == 'android:id/button1'))
    assert any(re.fullmatch(r'从 \d{4}-\d{2}-\d{2}', n.get('text', '')) for n in tree().iter('node'))
    click('结束日期：不限')
    tap(next(n for n in tree().iter('node') if n.get('resource-id') == 'android:id/button1'))
    assert any(re.fullmatch(r'至 \d{4}-\d{2}-\d{2}', n.get('text', '')) for n in tree().iter('node'))
    click('清除筛选')
    toggle()
    click('＋ 新增记录')
    texts = [n.get('text') for n in tree().iter('node')]
    assert all(t in texts for t in ('饮食', '驱虫', '就医', '用药', '体重', '状态'))
    adb('shell', 'input keyevent 4')
    root = tree()
    rows = [n for n in root.iter('node') if '，查看详情' in n.get('content-desc', '')]
    assert rows, 'Existing records should fit on the first screen'
    top = int(re.findall(r'\d+', rows[0].get('bounds'))[1])
    assert top < 560, 'Controls must leave room for records on the 432 x 960 emulator'
    OUT.joinpath('records-preview.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    print('PASS: compact layout, search, type, both dates, clear, all new-record types; existing data untouched')


if __name__ == '__main__':
    run()
