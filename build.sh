set -e
: "${KEY_PASS:?KEY_PASS fehlt}"
mkdir -p out
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out; mkdir -p out/cls
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J -0 arsc -F out/a.apk
javac -nowarn -source 8 -target 8 -bootclasspath $J -d out/cls src/app/schafklopper/*.java
dalvik-exchange --dex --min-sdk-version=23 --output=out/classes.dex out/cls
(cd out && aapt add a.apk classes.dex)
zipalign -f -p 4 out/a.apk out/b.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass "$KEY_PASS" -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=SchafKlopper
apksigner sign --ks key.jks --ks-pass "pass:$KEY_PASS" --min-sdk-version 23 --out Schaf-Klopper.apk out/b.apk
apksigner verify -v --min-sdk-version 23 Schaf-Klopper.apk
zipalign -c -p 4 Schaf-Klopper.apk && echo aligned
aapt dump badging Schaf-Klopper.apk; unzip -lv Schaf-Klopper.apk
