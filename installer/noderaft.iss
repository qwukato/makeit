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
DisableDirPage=yes
DisableReadyPage=yes
DisableWelcomePage=no
UsePreviousTasks=yes
AppCopyright=Noderaft · @qwukato
VersionInfoVersion={#AppVer}
VersionInfoDescription=Noderaft setup
UninstallFilesDir={app}\uninstall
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
CloseApplications=force
ChangesAssociations=yes
RestartApplications=no
ShowLanguageDialog=auto

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"
Name: "russian"; MessagesFile: "compiler:Languages\Russian.isl"

[Messages]
english.WelcomeLabel1=Welcome to Noderaft
english.WelcomeLabel2=Design interfaces on your phone, finish them on your desktop.%n%n•  Figma-style shortcuts, right-click menus and quick actions (Ctrl+/)%n•  Designs move between phone and computer over Wi-Fi%n•  Updates install by themselves from inside the app%n%nNoderaft [ver] will be installed for you only — no administrator needed.
russian.WelcomeLabel1=Добро пожаловать в Noderaft
russian.WelcomeLabel2=Рисуйте интерфейсы на телефоне, доделывайте на компьютере.%n%n•  Горячие клавиши и меню правой кнопки как в Figma, быстрые действия (Ctrl+/)%n•  Дизайны переходят между телефоном и компьютером по Wi-Fi%n•  Обновления ставятся сами, прямо из приложения%n%nNoderaft [ver] установится только для вас — права администратора не нужны.
english.FinishedHeadingLabel=Noderaft is ready
russian.FinishedHeadingLabel=Noderaft готов
english.FinishedLabel=Noderaft is installed. Find it in the Start menu or on your desktop.%n%nTip: open Phone ⇄ Computer on both devices to move designs over Wi-Fi.
russian.FinishedLabel=Noderaft установлен. Он в меню «Пуск» и на рабочем столе.%n%nСовет: откройте «Телефон ⇄ Компьютер» на обоих устройствах, чтобы переносить дизайны по Wi-Fi.
english.SelectTasksLabel2=Pick what you'd like, then press Install.
russian.SelectTasksLabel2=Выберите, что нужно, и нажмите «Установить».
english.ConfirmUninstall=Remove Noderaft from this computer?
russian.ConfirmUninstall=Удалить Noderaft с этого компьютера?
english.UninstalledAll=Noderaft has been removed. Thanks for trying it!
russian.UninstalledAll=Noderaft удалён. Спасибо, что попробовали!

[CustomMessages]
english.AssocTask=Open .noderaft files with Noderaft (double click a design sent from your phone)
russian.AssocTask=Открывать файлы .noderaft в Noderaft (двойной клик по дизайну с телефона)
english.OpenChannel=Open the Noderaft channel in Telegram
russian.OpenChannel=Открыть канал Noderaft в Telegram
english.Integration=Integration:
russian.Integration=Интеграция:
english.DesignFile=Noderaft design
russian.DesignFile=Дизайн Noderaft
english.DeleteData=Also delete your designs, styles and settings?%n%nChoose No to keep them — they'll be there if you install Noderaft again.
russian.DeleteData=Удалить также ваши дизайны, стили и настройки?%n%nНажмите «Нет», чтобы оставить их — они появятся снова, если установить Noderaft ещё раз.

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"
Name: "assoc"; Description: "{cm:AssocTask}"; GroupDescription: "{cm:Integration}"

[Registry]
Root: HKA; Subkey: "Software\Classes\.noderaft"; ValueType: string; ValueName: ""; ValueData: "Noderaft.Design"; Flags: uninsdeletevalue; Tasks: assoc
Root: HKA; Subkey: "Software\Classes\.noderaft"; ValueType: string; ValueName: "Content Type"; ValueData: "application/x-noderaft"; Flags: uninsdeletevalue; Tasks: assoc
Root: HKA; Subkey: "Software\Classes\Noderaft.Design"; ValueType: string; ValueName: ""; ValueData: "{cm:DesignFile}"; Flags: uninsdeletekey; Tasks: assoc
Root: HKA; Subkey: "Software\Classes\Noderaft.Design\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: "{app}\Noderaft.exe,0"; Tasks: assoc
Root: HKA; Subkey: "Software\Classes\Noderaft.Design\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\Noderaft.exe"" ""%1"""; Tasks: assoc

[Files]
Source: "..\composeApp\build\compose\binaries\main\app\Noderaft\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\Noderaft"; Filename: "{app}\Noderaft.exe"
Name: "{autodesktop}\Noderaft"; Filename: "{app}\Noderaft.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\Noderaft.exe"; Description: "{cm:LaunchProgram,Noderaft}"; Flags: nowait postinstall skipifsilent
Filename: "https://t.me/noderaft"; Description: "{cm:OpenChannel}"; Flags: postinstall shellexec skipifsilent unchecked nowait
; In-app updates run the setup silently with /RELAUNCH=1: open the new version straight away
Filename: "{app}\Noderaft.exe"; Flags: nowait; Check: ShouldRelaunch

[Code]
const
  { Material 3 lavender (TColor is $BBGGRR) }
  ColSurface = $FFF7FE;      { #FEF7FF }
  ColContainer = $FAF0F3;    { #F3F0FA-ish surface container }
  ColPrimary = $A45067;      { #6750A4 }
  ColOnSurface = $221B1D;    { #1D1B22 }
  ColVariant = $564549;      { #49454F }

function ShouldRelaunch: Boolean;
begin
  Result := ExpandConstant('{param:RELAUNCH|0}') = '1';
end;

procedure PaintForm(F: TSetupForm);
begin
  F.Color := ColSurface;
  F.Font.Name := 'Segoe UI';
end;

procedure InitializeWizard;
begin
  PaintForm(WizardForm);
  WizardForm.MainPanel.Color := ColContainer;
  WizardForm.WelcomePage.Color := ColSurface;
  WizardForm.InnerPage.Color := ColSurface;
  WizardForm.FinishedPage.Color := ColSurface;
  WizardForm.Bevel.Visible := False;
  WizardForm.Bevel1.Visible := False;
  WizardForm.PageNameLabel.Font.Color := ColOnSurface;
  WizardForm.PageNameLabel.Font.Size := 12;
  WizardForm.PageDescriptionLabel.Font.Color := ColVariant;
  WizardForm.WelcomeLabel1.Font.Color := ColPrimary;
  WizardForm.WelcomeLabel1.Font.Size := 18;
  WizardForm.WelcomeLabel2.Font.Color := ColOnSurface;
  WizardForm.WelcomeLabel2.Font.Size := 10;
  WizardForm.FinishedHeadingLabel.Font.Color := ColPrimary;
  WizardForm.FinishedHeadingLabel.Font.Size := 18;
  WizardForm.FinishedLabel.Font.Color := ColOnSurface;
  WizardForm.FinishedLabel.Font.Size := 10;
  WizardForm.TasksList.Color := ColSurface;
  WizardForm.RunList.Color := ColSurface;
  WizardForm.ProgressGauge.Height := ScaleY(6);
end;

{ One click: skip the folder page and go straight from the options to installing }
procedure CurPageChanged(CurPageID: Integer);
begin
  if CurPageID = wpSelectTasks then
    WizardForm.NextButton.Caption := SetupMessage(msgButtonInstall)
  else if CurPageID = wpFinished then
    WizardForm.NextButton.Caption := SetupMessage(msgButtonFinish);
end;

procedure InitializeUninstallProgressForm;
begin
  UninstallProgressForm.Color := ColSurface;
  UninstallProgressForm.MainPanel.Color := ColContainer;
  UninstallProgressForm.InnerPage.Color := ColSurface;
  UninstallProgressForm.Bevel.Visible := False;
  UninstallProgressForm.Bevel1.Visible := False;
  UninstallProgressForm.PageNameLabel.Font.Color := ColOnSurface;
  UninstallProgressForm.PageNameLabel.Font.Size := 12;
  UninstallProgressForm.PageDescriptionLabel.Font.Color := ColVariant;
  UninstallProgressForm.ProgressBar.Height := ScaleY(6);
end;

procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
var
  Dir: String;
begin
  if (CurUninstallStep = usPostUninstall) and not UninstallSilent then
  begin
    Dir := ExpandConstant('{userappdata}\Makeit');
    if DirExists(Dir) then
      if MsgBox(CustomMessage('DeleteData'), mbConfirmation, MB_YESNO or MB_DEFBUTTON2) = IDYES then
        DelTree(Dir, True, True, True);
  end;
end;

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
