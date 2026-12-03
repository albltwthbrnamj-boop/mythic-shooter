set -e
export JAVA_HOME=$HOME/b/jdk-17.0.21.1+2 PATH=$HOME/b/jdk-17.0.21.1+2/bin:$PATH; SDK=$HOME/b/sdk; BT=$SDK/build-tools/34.0.0; AJ=$SDK/platforms/android-34/android.jar
cd ~/g; rm -rf out && mkdir -p out/cls out/dex
javac -encoding UTF-8 -source 8 -target 8 -cp $AJ -d out/cls src/com/ahmed/mythic/*.java 2>&1 | grep -v -i warning || true
$BT/d8 --lib $AJ --output out/dex $(find out/cls -name '*.class')
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml --min-sdk-version 21 --target-sdk-version 33
cd out && cp dex/classes.dex . && zip -q base.apk classes.dex && $BT/zipalign -f 4 base.apk al.apk
[ -f ../ks.jks ] || keytool -genkeypair -keystore ../ks.jks -storepass mythic123 -keypass mythic123 -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Mythic" >/dev/null 2>&1
rm -f /downloads/MythicShooter-v1.apk
$BT/apksigner sign --ks ../ks.jks --ks-pass pass:mythic123 --out /downloads/MythicShooter-v1.apk al.apk
$BT/apksigner verify -v /downloads/MythicShooter-v1.apk | head -4; $BT/aapt2 dump badging /downloads/MythicShooter-v1.apk | head -8; ls -la /downloads/MythicShooter-v1.apk
