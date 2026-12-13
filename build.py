"""Build with Android SDK 36 and the JDK bundled with Android Studio."""
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

root = Path(__file__).resolve().parent
sdk = Path(os.getenv('ANDROID_HOME') or Path(os.environ['LOCALAPPDATA']) / 'Android/Sdk')
tools = sdk / 'build-tools/36.0.0'
android = sdk / 'platforms/android-36/android.jar'
jdk = Path(r'C:\Program Files\Android\Android Studio\jbr')
os.environ['JAVA_HOME'] = str(jdk)
output = root / 'QFXDoomed.apk'
kotlin = jdk.parent / 'plugins/Kotlin/kotlinc'


def run(*args):
    subprocess.run(args, check=True, cwd=root)


with tempfile.TemporaryDirectory() as temp:
    work = Path(temp)
    unsigned = work / 'unsigned.apk'
    aligned = work / 'aligned.apk'
    key = root / 'local-test.p12'
    run(tools / 'aapt.exe', 'package', '-f', '-M', 'AndroidManifest.xml',
        '-S', 'res', '-I', android, '-F', unsigned)
    run(kotlin / 'bin/kotlinc.bat', '-classpath', android, '-d', work / 'app.jar', 'AccountLauncher.kt', 'Account.kt', 'PaymentNumber.kt')
    run(jdk / 'bin/java.exe', '-cp', tools / 'lib/d8.jar', 'com.android.tools.r8.R8',
        '--release', '--min-api', '28', '--lib', android, '--pg-conf', 'rules.pro',
        '--output', work, work / 'app.jar', kotlin / 'lib/kotlin-stdlib.jar')
    with zipfile.ZipFile(unsigned, 'a', zipfile.ZIP_DEFLATED) as apk:
        apk.write(work / 'classes.dex', 'classes.dex')
        apk.write(root / 'reservations.js', 'assets/reservations.js')
    run(tools / 'zipalign.exe', '4', unsigned, aligned)
    if not key.exists():
        run(jdk / 'bin/keytool.exe', '-genkeypair', '-keystore', key, '-alias', 'test',
            '-keyalg', 'RSA', '-storepass', 'android', '-dname', 'CN=Local Cinema Lite', '-validity', '3650')
    run(tools / 'apksigner.bat', 'sign', '--ks', key, '--ks-pass', 'pass:android',
        '--v4-signing-enabled', 'false', '--out', output, aligned)
    run(tools / 'apksigner.bat', 'verify', '--verbose', output)
    print(output, output.stat().st_size, 'bytes')
