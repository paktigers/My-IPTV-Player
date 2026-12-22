# Install guide

Download the files from the [latest release](../../releases/latest).

## Android phone / tablet / Google TV
1. Download `android.apk`.
2. Open it and allow "Install unknown apps" when asked.
3. On Google TV, copy the APK with a USB drive or use the Downloader app.

## LG webOS (Developer Mode)
Needs a PC on the same network as the TV. The Developer Mode session expires and must be extended from the Developer Mode app (up to 1000 hours).
1. On the TV, install **Developer Mode** from the LG Content Store, open it, sign in with an LG developer account, switch **Dev Mode Status** and **Key Server** on, and restart the TV.
2. On the PC, install Node.js, then: `npm i -g @webos-tools/cli`
3. Add the TV (IP shown in the Developer Mode app):
   `ares-setup-device --add tv -i "host=TV_IP" -i "port=9922" -i "username=prisoner"`
4. Get the key (passphrase is shown in the Developer Mode app):
   `ares-novacom --device tv --getkey`
5. Install and start:
   `ares-install --device tv lg.ipk`
   `ares-launch --device tv com.my.iptv`

## Samsung Tizen
`samsung-unsigned.wgt` must be signed with a certificate that contains your TV's DUID, so each person signs it for their own TV.
1. Install **Tizen Studio** with the **TV Extensions** and **Samsung Certificate Extension**.
2. In Certificate Manager, create a **Samsung** certificate profile (choose TV, sign in with a Samsung account, add your TV's DUID).
3. On the TV, open **Apps**, enter `12345`, switch **Developer mode** on, type the PC's IP in **Host PC IP**, click OK and restart the TV. Both must be on the same network.
4. In Tizen Studio, **Tools → Device Manager → Remote Device Manager → +**, add the TV's IP, and switch the connection on.
5. Sign and install (replace the profile and device names):
   `tizen package -t wgt -s YOUR_PROFILE -- samsung-unsigned.wgt`
   `tizen install -n samsung-unsigned.wgt -t YOUR_TV_NAME`
6. Open **My IPTV** from the Apps panel.

Note: Samsung TVs cannot install apps from USB, and the app can only run on TVs whose DUID is in the certificate.
