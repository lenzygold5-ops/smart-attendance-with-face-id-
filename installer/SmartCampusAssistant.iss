; ---------------------------------------------------------------------------
; Smart Campus Assistant - native Windows installer (Inno Setup)
;
; Produces:  SmartCampusAssistant-Setup.exe
;
; Build (with Inno Setup installed):
;   "C:\Program Files\Inno Setup 7\ISCC.exe" /O"<out-dir>" \
;       "C:\Users\lenzy\SmartCampusAssistant\installer\SmartCampusAssistant.iss"
;
; The installer copies the Maven Assembly layout:
;   <install dir>\SmartCampusAssistant.vbs   (silent launcher)
;   <install dir>\SmartCampusAssistant.bat   (console launcher for diagnostics)
;   <install dir>\lib\*.jar
; ---------------------------------------------------------------------------

; --- [Setup] : general installer metadata -------------------------------
[Setup]
AppName=Smart Campus Assistant
AppVersion=1.0.0
AppPublisher=Smart Campus Assistant
AppPublisherURL=https://github.com/lenzygold5-ops/smart-attendance-with-face-id-
; Install to Program Files by default.
DefaultDirName={autopf}\Smart Campus Assistant
DefaultGroupName=Smart Campus Assistant
; The launcher script is the "main" file shown in Add/Remove programs.
UninstallDisplayIcon={app}\SmartCampusAssistant.bat
; Output name of the built installer.
OutputBaseFilename=SmartCampusAssistant-Setup
Compression=lzma
SolidCompression=yes
WizardStyle=modern
DisableProgramGroupPage=yes
PrivilegesRequiredOverridesAllowed=dialog

; --- [Files] : what gets installed --------------------------------------
; Source paths are resolved relative to this script's folder (installer\),
; hence the "..\" prefixes pointing back at the Maven project root.
[Files]
; Silent launcher (no console window) -> install root.
Source: "..\src\main\assembly\bin\SmartCampusAssistant.vbs"; DestDir: "{app}"; Flags: ignoreversion
; Console launcher for troubleshooting -> install root.
Source: "..\src\main\assembly\bin\SmartCampusAssistant.bat"; DestDir: "{app}"; Flags: ignoreversion
; Application jar -> lib\.
Source: "..\target\smart-campus-assistant-1.0.0.jar"; DestDir: "{app}\lib"; Flags: ignoreversion
; All runtime dependencies (JavaFX, OpenCV/OpenBLAS natives, OpenPDF, ZXing, MySQL...) -> lib\.
Source: "..\target\app\lib\*.jar"; DestDir: "{app}\lib"; Flags: ignoreversion

; --- [Icons] : shortcuts -------------------------------------------------
[Icons]
; Start Menu entry (VBS keeps the console hidden).
Name: "{group}\Smart Campus Assistant"; Filename: "{app}\SmartCampusAssistant.vbs"; IconFilename: "{app}\SmartCampusAssistant.bat"
; Optional desktop icon.
Name: "{userdesktop}\Smart Campus Assistant"; Filename: "{app}\SmartCampusAssistant.vbs"; IconFilename: "{app}\SmartCampusAssistant.bat"; Tasks: desktopicon

; --- [Tasks] -------------------------------------------------------------
[Tasks]
Name: "desktopicon"; Description: "Create a &desktop icon"; GroupDescription: "Additional icons:"

; --- [Run] : post-install behaviour --------------------------------------
; Launch the app after install (skipped for silent installs).
[Run]
; A .vbs file cannot be passed to CreateProcess directly (error 193), so start
; it through wscript.exe, exactly like double-clicking it in Explorer.
Filename: "{sys}\wscript.exe"; Parameters: """{app}\SmartCampusAssistant.vbs"""; WorkingDir: "{app}"; Description: "Launch Smart Campus Assistant"; Flags: nowait postinstall skipifsilent
