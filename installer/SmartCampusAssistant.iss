; ---------------------------------------------------------------------------
; Smart Campus Assistant - native Windows installer (Inno Setup)
;
; Produces:  SmartCampusAssistant-Setup.exe
;
; Build (with Inno Setup installed):
;   "C:\Program Files (x86)\Inno Setup 6 ISCC.exe" /S "installer\SmartCampusAssistant.iss"
;
; The installer copies the Maven Assembly layout:
;   <install dir>\SmartCampusAssistant.bat
;   <install dir>\lib\*.jar
; ---------------------------------------------------------------------------

[Setup]
AppName=Smart Campus Assistant
AppVersion=1.0.0
AppPublisher=Smart Campus Assistant
AppPublisherURL=https://github.com/lenzygold5-ops/smart-attendance-with-face-id-
DefaultDirName={autopf}\Smart Campus Assistant
DefaultGroupName=Smart Campus Assistant
UninstallDisplayIcon={app}\SmartCampusAssistant.bat
OutputBaseFilename=SmartCampusAssistant-Setup
Compression=lzma
SolidCompression=yes
WizardStyle=modern
DisableProgramGroupPage=yes
PrivilegesRequiredOverridesAllowed=dialog

[Files]
Source: "..\src\main\assembly\bin\SmartCampusAssistant.bat"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\target\smart-campus-assistant-1.0.0.jar"; DestDir: "{app}\lib"; Flags: ignoreversion
Source: "..\target\app\lib\*.jar"; DestDir: "{app}\lib"; Flags: ignoreversion

[Icons]
Name: "{group}\Smart Campus Assistant"; Filename: "{app}\SmartCampusAssistant.bat"; IconFilename: "{app}\SmartCampusAssistant.bat"
Name: "{userdesktop}\Smart Campus Assistant"; Filename: "{app}\SmartCampusAssistant.bat"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "Create a &desktop icon"; GroupDescription: "Additional icons:"

[Run]
Filename: "{app}\SmartCampusAssistant.bat"; Description: "Launch Smart Campus Assistant"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "{app}\SmartCampusAssistant.bat"; Flags: nowait
