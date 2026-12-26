# NozyMic (source; not yet built or audio-tested)

## Build (web browser only)
1. Create a free account at github.com, then a new repository.
2. Unzip this project. Use "uploading an existing file" and drag in everything, including the `.github` folder. Commit.
3. Open Actions, wait for "Build NozyMic", then download both items at the bottom of the run and unzip them.

## Use
1. PC: install VB-CABLE from https://vb-audio.com/Cable/ and restart.
2. PC: run NozyMicSetup.exe. Phone: install NozyMic.apk.
3. Same Wi-Fi. Press START SERVER and keep the app open on screen.
4. On the PC enter the IP and pairing code, then CONNECT.
5. In Discord, OBS or games choose **CABLE Output** as the microphone.

The setup file is unsigned, so Windows may warn about or block it. Do not turn off security features for it.

## Audio test (needs your PC and phone)
1. Connect, speak, and check that the NozyMic level bar moves.
2. Windows Settings > System > Sound > Input > CABLE Output: speak and check its level moves.
3. Turn Wi-Fi off and on: it should reconnect.
4. Press STOP SERVER: the sound must stop.
