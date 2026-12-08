; Noderaft for Windows: a light, Material-styled installer and uninstaller (Inno Setup 6).
; Built by CI from the app image made by `createDistributable`. APP_VERSION comes from the environment.

#define AppVer GetEnv("APP_VERSION")
#if AppVer == ""
  #define AppVer "1.0.0"
#endif

[Setup]
AppId={{9B7E3A52-4C1D-4E8B-A6F2-6E0D2B7C1A10}
AppName=Noderaft
AppVersion={#AppVer}
AppVerName=Noderaft {#AppVer}
AppPublisher=Noderaft
AppPublisherURL=https://t.me/noderaft
AppSupportURL=https://github.com/qwukato/noderaft/issues
AppUpdatesURL=https://github.com/qwukato/noderaft/releases
DefaultDirName={autopf}\Noderaft
DefaultGroupName=Noderaft
DisableProgramGroupPage=yes
DisableDirPage=auto
DisableReadyPage=yes
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=..\out
OutputBaseFilename=noderaft-setup
SetupIconFile=..\composeApp\icons\noderaft.ico
UninstallDisplayIcon={app}\Noderaft.exe
UninstallDisplayName=Noderaft
WizardStyle=modern
WizardSizePercent=110
WizardImageFile=wizard.bmp,wizard-2x.bmp
WizardSmallImageFile=small.bmp,small-2x.bmp
WizardImageStretch=yes
Compression=lzma2/ultra64
SolidCompression=yes
CloseApplications=yes
RestartApplications=no
ShowLanguageDialog=auto

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"
Name: "russian"; MessagesFile: "compiler:Languages\Russian.isl"

[Messages]
english.WelcomeLabel1=Welcome to Noderaft
english.WelcomeLabel2=Design interfaces on your phone, finish them on your desktop.%n%nThis will install Noderaft [ver] on your computer. It takes about a minute.
russian.WelcomeLabel1=Добро пожаловать в Noderaft
russian.WelcomeLabel2=Рисуйте интерфейсы на телефоне, доделывайте на компьютере.%n%nСейчас на компьютер установится Noderaft [ver]. Это займёт около минуты.
english.FinishedHeadingLabel=Noderaft is ready
russian.FinishedHeadingLabel=Noderaft готов

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "..\composeApp\build\compose\binaries\main\app\Noderaft\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\Noderaft"; Filename: "{app}\Noderaft.exe"
Name: "{autodesktop}\Noderaft"; Filename: "{app}\Noderaft.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\Noderaft.exe"; Description: "{cm:LaunchProgram,Noderaft}"; Flags: nowait postinstall skipifsilent

[Code]
{ Earlier versions came as an .msi (named Makeit or Noderaft): remove it quietly so there is only one Noderaft. }
procedure RemoveOldMsi(Root: Integer; Key: String);
var
  Names: TArrayOfString;
  I, Code: Integer;
  DisplayName, Uninst: String;
begin
  if RegGetSubkeyNames(Root, Key, Names) then
    for I := 0 to GetArrayLength(Names) - 1 do
      if RegQueryStringValue(Root, Key + '\' + Names[I], 'DisplayName', DisplayName) and
         RegQueryStringValue(Root, Key + '\' + Names[I], 'UninstallString', Uninst) then
        if ((CompareText(DisplayName, 'Noderaft') = 0) or (CompareText(DisplayName, 'Makeit') = 0)) and
           (Pos('msiexec', Lowercase(Uninst)) > 0) then
          Exec('msiexec.exe', '/x ' + Names[I] + ' /passive /norestart', '', SW_SHOW, ewWaitUntilTerminated, Code);
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if CurStep = ssInstall then
  begin
    RemoveOldMsi(HKCU, 'Software\Microsoft\Windows\CurrentVersion\Uninstall');
    RemoveOldMsi(HKLM, 'Software\Microsoft\Windows\CurrentVersion\Uninstall');
  end;
end;
