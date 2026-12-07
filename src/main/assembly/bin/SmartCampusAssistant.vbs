' ===========================================================================
'  Smart Campus Assistant - silent launcher
'
'  Starts SmartCampusAssistant.bat with a hidden console window, so normal
'  users never see the black terminal. The batch file still does all the work
'  (Java detection, MySQL start, JavaFX module path).
'
'  Use SmartCampusAssistant.bat directly when you need to see startup errors.
' ===========================================================================
Option Explicit

Dim fso, shell, appDir, batPath, exitCode

Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")

appDir = fso.GetParentFolderName(WScript.ScriptFullName)
batPath = fso.BuildPath(appDir, "SmartCampusAssistant.bat")

If Not fso.FileExists(batPath) Then
    MsgBox "SmartCampusAssistant.bat was not found next to this launcher.", _
           16, "Smart Campus Assistant"
    WScript.Quit 1
End If

shell.CurrentDirectory = appDir

' 0 = hidden window, True = wait so the exit code can be checked.
exitCode = shell.Run(Chr(34) & batPath & Chr(34) & " --hidden", 0, True)

If exitCode <> 0 Then
    MsgBox "Smart Campus Assistant could not start." & vbCrLf & vbCrLf & _
           "Run SmartCampusAssistant.bat from a command prompt to see the " & _
           "detailed error message.", _
           16, "Smart Campus Assistant"
End If
