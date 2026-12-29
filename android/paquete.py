"""python3 paquete.py SALIDA.zip MINAPK CLAVE.pem [CARPETA_DE_FICHAS]: actualización de pantallas (web/) y fichas sin pasar por el PC. Se firma con la llave del APK; Paquete.java la revisa. MINAPK: versionCode mínimo que la entiende."""
import sys, os, re, json, zipfile, hashlib, subprocess, tempfile
sal, minimo, clave = sys.argv[1:4]; w = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'web'); A = {n: open(os.path.join(w, n), 'rb').read() for n in ('index.html', 'panel.html', 'logica.js', 'uso.js', 'solicitudes.js')}
v = os.environ.get('VER') or re.search(rb"VERSION='([\d.]+)'", A['index.html']).group(1).decode(); A['version.json'] = json.dumps({'version': v, 'minApk': int(minimo)}).encode()
if len(sys.argv) > 4: A.update({n: open(os.path.join(sys.argv[4], n), 'rb').read() for n in os.listdir(sys.argv[4])})
txt = ''.join(f'{n}\n{hashlib.sha256(A[n]).hexdigest()}\n' for n in sorted(A)).encode()
with tempfile.NamedTemporaryFile() as f: f.write(txt); f.flush(); A['firma'] = subprocess.run(['openssl', 'dgst', '-sha256', '-sign', clave, f.name], check=True, capture_output=True).stdout
with zipfile.ZipFile(sal, 'w', zipfile.ZIP_DEFLATED) as z:
    for n in sorted(A): z.writestr(n, A[n])
print(sal, v, len(A), 'archivos')
