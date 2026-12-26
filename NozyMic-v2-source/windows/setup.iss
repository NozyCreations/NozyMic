[Setup]
AppName=NozyMic
AppVersion=0.1
DefaultDirName={autopf}\NozyMic
OutputBaseFilename=NozyMicSetup
SetupIconFile=logo.ico
ArchitecturesAllowed=x64
ArchitecturesInstallIn64BitMode=x64
[Files]
Source: "..\out\NozyMic.exe"; DestDir: "{app}"
[Icons]
Name: "{autoprograms}\NozyMic"; Filename: "{app}\NozyMic.exe"
Name: "{autodesktop}\NozyMic"; Filename: "{app}\NozyMic.exe"
[Run]
Filename: "https://vb-audio.com/Cable/"; Description: "Open the VB-CABLE download page (required virtual microphone)"; Flags: shellexec postinstall skipifsilent
Filename: "{app}\NozyMic.exe"; Description: "Start NozyMic"; Flags: nowait postinstall skipifsilent
