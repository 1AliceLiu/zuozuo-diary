"""Build/test with the Android SDK already on this computer; no Gradle download."""
import os
import pathlib
import subprocess
import sys
import secrets
import shutil
import zipfile
import tempfile

ROOT = pathlib.Path(__file__).resolve().parent
SOURCE_ROOT = ROOT
JDK = pathlib.Path(os.environ.get('ZUOZUO_JDK', 'D:/Android Studio/jbr'))
SDK = pathlib.Path(os.environ.get('ZUOZUO_SDK', 'C:/Users/admin/AppData/Local/Android/Sdk'))
TOOLS = SDK / 'build-tools/36.0.0'
PLATFORM = SDK / 'platforms/android-37.0/android.jar'
SRC = ROOT / 'app/src/main/java'
BUILD = ROOT / 'build'


def run(*args):
    command = []
    for arg in args:
        if isinstance(arg, pathlib.Path) and arg.is_relative_to(ROOT):
            arg = arg.relative_to(ROOT)
        command.append(str(arg))
    subprocess.run(command, cwd=ROOT, check=True)


def test():
    dest = BUILD / 'tests'
    dest.mkdir(parents=True, exist_ok=True)
    sources = [SRC / 'com/zuozuo/diary' / f for f in ('Models.java', 'Reports.java')]
    run(JDK / 'bin/javac.exe', '--release', '8', '-Xlint:-options', '-encoding', 'UTF-8', '-d', dest,
        *sources, ROOT / 'tests/CoreTest.java')
    run(JDK / 'bin/java.exe', '-ea', '-cp', dest, 'com.zuozuo.diary.CoreTest')


def sign(source, dest):
    signing = ROOT / '.signing'
    signing.mkdir(exist_ok=True)
    password_file = signing / 'password.txt'
    if not password_file.exists():
        password_file.write_text(secrets.token_urlsafe(32), encoding='ascii')
    os.environ['ZUOZUO_SIGNING_PASSWORD'] = password_file.read_text(encoding='ascii').strip()
    key = signing / 'zuozuo-release.p12'
    if not key.exists():
        run(JDK / 'bin/keytool.exe', '-genkeypair', '-keystore', key, '-storetype', 'PKCS12',
            '-storepass:env', 'ZUOZUO_SIGNING_PASSWORD', '-keypass:env', 'ZUOZUO_SIGNING_PASSWORD',
            '-alias', 'zuozuo', '-keyalg', 'RSA', '-keysize', '3072', '-validity', '10000',
            '-dname', 'CN=Zuozuo Diary, O=Personal, C=CN')
    aligned = BUILD / ('aligned-' + source.name)
    run(TOOLS / 'zipalign.exe', '-f', '-p', '4', source, aligned)
    run(JDK / 'bin/java.exe', '-jar', TOOLS / 'lib/apksigner.jar', 'sign', '--ks', key,
        '--ks-pass', 'env:ZUOZUO_SIGNING_PASSWORD', '--ks-key-alias', 'zuozuo', '--out', dest, aligned)
    run(JDK / 'bin/java.exe', '-jar', TOOLS / 'lib/apksigner.jar', 'verify', '--verbose', dest)


def dex(classes, name):
    jar = BUILD / (name + '.jar')
    run(JDK / 'bin/jar.exe', 'cf', jar, '-C', classes, '.')
    directory = BUILD / (name + '-dex')
    directory.mkdir(exist_ok=True)
    run(JDK / 'bin/java.exe', '-cp', TOOLS / 'lib/d8.jar', 'com.android.tools.r8.D8',
        '--lib', PLATFORM, '--min-api', '26', '--output', directory, jar)
    return directory


def build():
    BUILD.mkdir(exist_ok=True)
    classes, generated = BUILD / 'classes', BUILD / 'generated'
    classes.mkdir(exist_ok=True)
    generated.mkdir(exist_ok=True)
    run(TOOLS / 'aapt2.exe', 'compile', *sorted(f for f in (ROOT / 'app/src/main/res').rglob('*') if f.is_file()), '-o', BUILD / 'res.zip')
    run(TOOLS / 'aapt2.exe', 'link', '-o', BUILD / 'resources.apk', '-I', PLATFORM,
        '--manifest', ROOT / 'app/src/main/AndroidManifest.xml', '--java', generated, BUILD / 'res.zip')
    run(JDK / 'bin/javac.exe', '--release', '8', '-Xlint:-options', '-encoding', 'UTF-8',
        '-cp', PLATFORM, '-d', classes, *SRC.rglob('*.java'), *generated.rglob('*.java'))
    dex_dir = dex(classes, 'app')
    unsigned = BUILD / 'unsigned.apk'
    shutil.copyfile(BUILD / 'resources.apk', unsigned)
    with zipfile.ZipFile(unsigned, 'a') as apk:
        for f in dex_dir.glob('*.dex'):
            apk.write(f, f.name)
    dest = ROOT / 'dist/zuozuo-diary-1.3.2.apk'
    sign(unsigned, dest)
    shutil.copyfile(dest, ROOT / 'dist/左左日记-1.3.2.apk')
    print('APK ready:', dest.name, dest.stat().st_size, 'bytes')


def device_tests():
    classes = BUILD / 'device-test-classes'
    classes.mkdir(exist_ok=True)
    run(JDK / 'bin/javac.exe', '--release', '8', '-Xlint:-options', '-encoding', 'UTF-8',
        '-cp', str(PLATFORM) + os.pathsep + str(BUILD / 'app.jar'), '-d', classes, ROOT / 'tests/DeviceTests.java', ROOT / 'tests/ShowcaseScreenshots.java')
    dex_dir = dex(classes, 'device-tests')
    unsigned = BUILD / 'test-unsigned.apk'
    run(TOOLS / 'aapt2.exe', 'link', '-o', unsigned, '-I', PLATFORM, '--manifest', ROOT / 'tests/AndroidManifest.xml')
    with zipfile.ZipFile(unsigned, 'a') as apk:
        for f in dex_dir.glob('*.dex'):
            apk.write(f, f.name)
    sign(unsigned, BUILD / 'device-tests.apk')


if __name__ == '__main__':
    command = sys.argv[1] if len(sys.argv) > 1 else 'build'
    # The local Windows JVM uses MS950 for native paths. Stage builds in an ASCII temp directory.
    ROOT = pathlib.Path(tempfile.mkdtemp(prefix='zuozuo-build-'))
    for folder in ('app', 'tests', '.signing'):
        if (SOURCE_ROOT / folder).exists():
            shutil.copytree(SOURCE_ROOT / folder, ROOT / folder)
    (ROOT / 'dist').mkdir()
    (ROOT / 'tools').mkdir()
    shutil.copyfile(PLATFORM, ROOT / 'tools/android.jar')
    PLATFORM = ROOT / 'tools/android.jar'
    SRC = ROOT / 'app/src/main/java'
    BUILD = ROOT / 'build'
    if command in ('test', 'build', 'all'):
        test()
    if command in ('build', 'all'):
        build()
    if command in ('device-tests', 'all'):
        if command == 'device-tests':
            shutil.copytree(SOURCE_ROOT / 'build/classes', BUILD / 'classes', dirs_exist_ok=True)
            shutil.copyfile(SOURCE_ROOT / 'build/app.jar', BUILD / 'app.jar')
        device_tests()
    for folder in ('build', 'dist', '.signing'):
        if (ROOT / folder).exists():
            shutil.copytree(ROOT / folder, SOURCE_ROOT / folder, dirs_exist_ok=True)
    print('Build workspace:', ROOT)
