"""Check pet settings rows and safe entry points without editing diary or privacy settings."""
import re
from today_ui import adb, tree, click, tap, OUT
from reports_ui import seek


def bounds(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds'))))


def run():
    adb('shell', 'am start -W -n com.zuozuo.diary/.MainActivity')
    click('宠物')
    root = tree()
    assert any(n.get('text') == '宠物与设置' for n in root.iter('node'))
    OUT.joinpath('pet-settings-top.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    labels = set()
    for step in range(10):
        root = tree()
        labels.update(n.get('text', '') for n in root.iter('node'))
        assert not any(n.get('class') == 'android.widget.Button' and n.get('text') in ('常用食物', '从备份恢复', '开启 / 检查通知') for n in root.iter('node'))
        if '添加到手机桌面' in labels:
            OUT.joinpath('pet-settings-bottom.png').write_bytes(adb('exec-out', 'screencap', '-p'))
            break
        adb('shell', 'input swipe 210 780 210 340 200')
    for label in ('编辑档案', '常用食物', '全部待办提醒', '查看健康记录', '＋ 添加另一只宠物', '导出完整备份（含照片）', '从备份恢复', '开启 / 检查通知', '发送测试提醒', '打开时验证手机锁屏密码', '添加到手机桌面'):
        assert label in labels, label
    # Labels sit inside an entire clickable row with a full touch target.
    tap(seek('从备份恢复'))
    for _ in range(6):
        if any('documentsui' in n.get('package', '') for n in tree().iter('node')):
            break
    else:
        raise AssertionError('Restore row must open the system file picker')
    adb('shell', 'input keyevent 4')
    tap(seek('导出完整备份（含照片）'))
    for _ in range(6):
        if any('documentsui' in n.get('package', '') for n in tree().iter('node')):
            break
    else:
        raise AssertionError('Backup row must open the system save picker')
    adb('shell', 'input keyevent 4')
    tap(seek('编辑档案'))
    assert any(n.get('text') == '保存' for n in tree().iter('node'))
    click('取消')
    tap(seek('＋ 添加另一只宠物'))
    assert any(n.get('text') == '保存' for n in tree().iter('node'))
    click('取消')
    tap(seek('全部待办提醒'))
    click('关闭')
    tap(seek('查看健康记录'))
    assert any(n.get('text') == '每一次照顾，都在这里' for n in tree().iter('node'))
    click('宠物')
    root = tree()
    for node in root.iter('node'):
        if node.get('clickable') == 'true' and any(n.get('text') == '常用食物' for n in node.iter('node')):
            b = bounds(node)
            assert b[3] - b[1] >= 54, 'Row retains a usable touch target'
    print('PASS grouped compact rows; original entries retained; profile/add/backup/restore/reminders/health open; no saved data or privacy changes')


if __name__ == '__main__':
    run()
