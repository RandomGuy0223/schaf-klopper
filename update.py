"""Baut update.json, signiert mit dem Schluessel der App."""
import json,base64,subprocess,re,os
h=open('assets/index.html',encoding='utf-8').read()
g=lambda k:re.search(r"const VER=\{.*?"+k+r":(?:'([^']*)'|(\d+))",h)
code=int(os.environ.get('CODE') or g('code')[2]);name=os.environ.get('NAME') or g('name')[1]
if os.environ.get('CODE'):h=h.replace(f"VER={{code:{g('code')[2]},name:'{g('name')[1]}'",f"VER={{code:{code},name:'{name}'")
d=json.dumps(dict(code=code,name=name,news=g('news')[1],minApk=6,html=h),ensure_ascii=False).encode()
subprocess.run("[ -f out/k.pem ] || (keytool -importkeystore -srckeystore key.jks -srcstorepass $KEY_PASS -destkeystore out/k.p12 -deststoretype PKCS12 -deststorepass $KEY_PASS -noprompt; openssl pkcs12 -in out/k.p12 -passin pass:$KEY_PASS -nodes -nocerts -out out/k.pem)",shell=True,check=True,capture_output=True)
sig=subprocess.run(['openssl','dgst','-sha256','-sign','out/k.pem'],input=d,capture_output=True,check=True).stdout
json.dump(dict(daten=base64.b64encode(d).decode(),signatur=base64.b64encode(sig).decode()),open(os.environ.get('OUT','update.json'),'w'))
print('update.json',name,code,len(d))
