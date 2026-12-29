# Make your first video

You need a video of the flight and its log. Without a video, you can still show the widgets alone.

| File | Kinds |
|---|---|
| Log | `.bin` from the flight controller, `.tlog` from the ground station, or `.csv` |
| Video | MP4, MOV, MKV and other usual kinds |

## 1. Choose the video

Press **New Project** and choose the video, or **Continue without video**. Then:

- Set where it begins and ends with **Set Start** and **Set End**.
- Turn it, or change its colours, if you like.

Press **Next**.

## 2. Choose the log

Widgets whose data is missing in the log are grey and cannot be added.
A label with "EST." means that the value was calculated and not measured, such as the airspeed without a sensor.

Every program writes `.csv` files differently, so the app asks which column holds which value and in which unit. It fills
in its best guess. Compare the examples on the right, in metric units, with what you know about the flight, correct what
is wrong, and press **Open**. Only the time and one more value are required. The project remembers your choice.

## 3. Match the log to the video

The log and the video rarely start at the same moment. Open the **Sync** tab:

1. Pause the video where something recognisable happens, such as the takeoff.
2. Choose the same moment in the list.
3. Press **Match**.

The two bars show how the video and the log lie on the same time line. The thick line is the moment you see now, and the
thin one in the log is the moment chosen in the list. Three dots mean that the log ends before the video starts, or the
other way round. The widgets then show the last or first value of the log.

You can also enter the numbers yourself, or point at a field and turn the mouse wheel. Hold Shift for larger steps:

- **Offset** is how far the log is when the video starts. With 30, the video starts 30 seconds after the log, and with
  -30 it starts 30 seconds before it.
- **Speed** makes the log run faster or slower than the video: 2 is twice as fast, and 0.25 fits a video in 4x slow
  motion. The start of the video stays matched, so press **Match** again if you matched another moment.

## 4. Place the widgets

- Add a widget from the **Widget** tab and drag it to its place.
- Change its style, colours and size under **Properties**.
- Change which widget is in front in the **Layers** tab.
- Choose metric or imperial units under **Page settings**.

| Key | Does |
|---|---|
| Space | Play and pause |
| Delete | Removes the selected widget |
| Escape | Selects nothing |
| Ctrl+Z, Ctrl+Shift+Z | Undo, redo |
| Ctrl+S | Saves the project |

On a Mac, use Cmd instead of Ctrl.

## 5. Export

Press **Export**. The settings fit most videos as they are. **Encode with** chooses between the graphics card, which is
faster, and the processor.

## New releases

Each time the app starts, it asks GitHub once whether there is a new release. If there is one, a bell appears beside
**Settings**. Click it to open the download page. Without internet, nothing appears.

## New widgets

The bell also tells when there are new or better widgets. Click **Download** to get them. You can use them at once, also in
the project that is open. Nothing is downloaded without your click.

If a project uses a widget style that you do not have, a message names it and another style is shown. Download the new
widgets, or update the app, and the right style is back.

To stop the app from asking for releases and widgets, turn off **Look for updates** in the settings.

## If something goes wrong

Look at the [known issues](known-issues.md) first. Otherwise
[report it](https://github.com/nikipoatgit/widget-overlay/issues). The file `.widget-overlay/app.log` in your home folder
helps to find the cause. It contains names of your files and folders, so remove what others should not see.
