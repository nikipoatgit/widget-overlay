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

Only data that the log contains is offered as a widget.

A `.csv` file needs a column `time` or `timestamp` in seconds, or `time_us` in microseconds. Other columns are found by
their names, such as `roll`, `pitch`, `heading`, `lat`, `lon`, `altitude`, `ground_speed` and `voltage`. Values are metric,
and signal and remaining battery are percentages from 0 to 100.

## 3. Match the log to the video

The log and the video rarely start at the same moment. Open the **Sync** tab:

1. Pause the video where something recognisable happens, such as arming the motors.
2. Choose the same moment in the list.
3. Press **Match**. Correct the rest with **Fine adjustment**.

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

## If something goes wrong

Look at the [known issues](known-issues.md) first. Otherwise
[report it](https://github.com/nikipoatgit/widget-overlay/issues). The file `.widget-overlay/app.log` in your home folder
helps to find the cause. It contains names of your files and folders, so remove what others should not see.
