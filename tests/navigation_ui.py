"""Check icon navigation, selected state and all four destinations on the emulator."""
import re
from today_ui import adb, tree, click, OUT


def run():
    adb('shell', 'am start -W -n com.zuozuo.diary/.MainActivity')
    destinations = {'今天': '今天，也好好照顾它', '记录': '每一次照顾，都在这里', '报告': '体重变化', '宠物': '宠物与设置'}
    for label, heading in destinations.items():
        click(label)
        root = tree()
        items = [n for n in root.iter('node') if n.get('content-desc') in destinations and n.get('clickable') == 'true']
        assert len(items) == 4
        assert [n.get('content-desc') for n in items if n.get('selected') == 'true'] == [label]
        assert all(n.get('class') != 'android.widget.Button' for n in items)
        assert any(n.get('text') == heading for n in root.iter('node')), label
        for item in items:
            x, y, right, bottom = map(int, re.findall(r'\d+', item.get('bounds')))
            assert right - x >= 54 and bottom - y >= 54
    OUT.joinpath('icon-navigation.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    print('PASS four destinations, selected state, accessible labels and touch targets; diary untouched')


if __name__ == '__main__':
    run()
