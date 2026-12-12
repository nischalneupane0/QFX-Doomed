"""Offline inventory of the installed QFX Android build. Requires Python and Android SDK build tools."""
from pathlib import Path
import csv, hashlib, os, re, subprocess, tempfile, zipfile
root = Path(__file__).resolve().parent
out = root / 'analysis'
out.mkdir(exist_ok=True)
sdk = Path(os.getenv('ANDROID_HOME') or Path(os.environ['LOCALAPPDATA']) / 'Android/Sdk')
tools = sdk / 'build-tools' / '36.0.0'


def save(name, lines):
    (out / name).write_text(''.join(line + '\n' for line in lines), encoding='utf-8')


def digest(data):
    return hashlib.sha256(data).hexdigest()


apks = sorted((root / 'apk').glob('*.apk'))
save('SHA256SUMS.txt', [f'{digest(p.read_bytes())}  apk/{p.name}' for p in apks])
with (out / 'files.csv').open('w', encoding='utf-8', newline='') as f:
    writer = csv.writer(f)
    writer.writerow(['apk', 'entry', 'uncompressed_bytes'])
    for path in apks:
        with zipfile.ZipFile(path) as z:
            for item in z.infolist():
                writer.writerow([path.name, item.filename, item.file_size])

base = root / 'apk/base.apk'
for name, args in [('manifest', ['xmltree', base, 'AndroidManifest.xml']), ('badging', ['badging', base])]:
    data = subprocess.check_output([tools / 'aapt.exe', 'dump', *args])
    (out / (name + '.txt')).write_bytes(data)

with zipfile.ZipFile(root / 'apk/split_config.arm64_v8a.apk') as z:
    app = z.read('lib/arm64-v8a/libapp.so')
assert app[:4] == b'\x7fELF'
paths = {}
for match in re.finditer(rb'package:([a-zA-Z0-9_]+)/[\w./-]+?\.dart', app):
    paths.setdefault(match[0].decode(), match.start())
save('dart-paths.tsv', ['libapp.so_offset\tpackage_uri'] +
     [f'0x{paths[p]:08x}\t{p}' for p in sorted(paths)])
packages = sorted(set(p.split('/')[0][8:] for p in paths))
save('packages.tsv', ['package\tunique_paths'] +
     [f'{pkg}\t{sum(p.startswith("package:" + pkg + "/") for p in paths)}' for pkg in packages])
qfx = sorted(p.split('/', 1)[1] for p in paths if p.startswith('package:qfx_cinemas/'))
save('qfx-files.txt', qfx)
print(len(qfx), 'QFX paths,', len(packages), 'packages')
with zipfile.ZipFile(base) as z, tempfile.TemporaryDirectory() as tmp:
    dex = Path(tmp) / 'classes2.dex'
    dex.write_bytes(z.read(dex.name))
    lines = []
    with subprocess.Popen([tools / 'dexdump.exe', '-d', dex], stdout=subprocess.PIPE) as proc:
        for line in proc.stdout:
            if line.startswith(b'Class #') and lines:
                break
            if lines or (b'Class descriptor' in line and b'Lcom/exolutus/qfxcinemas/MainActivity;' in line):
                lines.append(line.decode('utf-8', errors='replace').rstrip())
        if lines:
            proc.terminate()
    if not lines:
        raise RuntimeError('Launcher class missing')
    save('MainActivity.txt', lines)
