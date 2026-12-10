"""Start an isolated headless emulator with its documented terminal shell."""
import os
from pathlib import Path
import subprocess
import tempfile

sdk = Path('C:/Users/admin/AppData/Local/Android/Sdk')
image = sdk / 'system-images/android-37.0/google_apis_playstore/x86_64'
work = Path(tempfile.gettempdir()) / 'zuozuo-emulator'
work.mkdir(exist_ok=True)
avd = work / 'zuozuo-test.avd'
avd.mkdir(exist_ok=True)
(work / 'zuozuo-test.ini').write_text(f'avd.ini.encoding=UTF-8\npath={avd}\ntarget=android-37\n', encoding='utf-8')
(avd / 'config.ini').write_text(f'''avd.ini.encoding=UTF-8
AvdId=zuozuo-test
abi.type=x86_64
hw.cpu.arch=x86_64
hw.cpu.ncore=2
hw.ramSize=2048
hw.lcd.width=432
hw.lcd.height=960
hw.lcd.density=180
hw.keyboard=yes
hw.mainKeys=no
hw.gpu.enabled=yes
hw.gpu.mode=swiftshader
disk.dataPartition.size=2048M
image.sysdir.1={image}
tag.id=google_apis_playstore
PlayStore.enabled=true
''', encoding='utf-8')
env = os.environ.copy()
env['ANDROID_AVD_HOME'] = str(work)
env['ANDROID_EMULATOR_HOME'] = str(work)
env['ANDROID_USER_HOME'] = str(work)
subprocess.run([str(sdk / 'emulator/emulator.exe'), '-avd', 'zuozuo-test', '-no-window', '-no-audio', '-no-snapshot', '-no-boot-anim', '-gpu', 'swiftshader', '-shell', '-port', '5580'], env=env, cwd=work, check=True)
