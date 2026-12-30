package niui.icons;

import java.util.ArrayList;
import java.util.List;

/// The CPUI line icon catalog, adapted under Apache License 2.0.
/// Geometry is decoded when an icon is first drawn.
public enum Icons implements Icon {
    /// An alarm clock.
    ALARM_CLOCK("AlarmClock", Category.TIME, "alarm|clock|reminder|wake", "C 12 13 7.5;L 12 9.5 12 13;L 12 13 14.5 14.5;L 3 6 6 3;L 18 3 21 6;L 6.7 18.3 5 20.5;L 17.3 18.3 19 20.5"),
    /// An exclamation mark in a circle: alert.
    ALERT("Alert", Category.STATUS, "exclamation|circle|error|attention", "C 12 12 9;L 12 7.5 12 12.818;C 12 15.682 0.205"),
    /// Lines centered: align center.
    ALIGN_CENTER("AlignCenter", Category.TEXT, "align|center|text|paragraph", "L 4 6 20 6;L 7 10 17 10;L 4 14 20 14;L 7 18 17 18"),
    /// Lines of equal length: justify.
    ALIGN_JUSTIFY("AlignJustify", Category.TEXT, "align|justify|text|paragraph", "L 4 6 20 6;L 4 10 20 10;L 4 14 20 14;L 4 18 20 18"),
    /// Lines aligned to the left edge.
    ALIGN_LEFT("AlignLeft", Category.TEXT, "align|left|text|paragraph", "L 4 6 20 6;L 4 10 14 10;L 4 14 20 14;L 4 18 14 18"),
    /// Lines aligned to the right edge.
    ALIGN_RIGHT("AlignRight", Category.TEXT, "align|right|text|paragraph", "L 4 6 20 6;L 10 10 20 10;L 4 14 20 14;L 10 18 20 18"),
    /// Angle brackets without a slash: source code or markup.
    ANGLE_BRACKETS("AngleBrackets", Category.DEVELOPMENT, "angle|brackets|code|markup", "L 8.786 5.571 3 12;L 3 12 8.786 18.429;L 15.214 5.571 21 12;L 21 12 15.214 18.429"),
    /// A box with a lid: archive.
    ARCHIVE("Archive", Category.ACTIONS, "archive|box|store|storage", "L 5 4 19 4;L 21 6 21 7;L 19 9 5 9;L 3 7 3 6;A 5 6 2 180 90;A 19 6 2 270 90;A 19 7 2 0 90;A 5 7 2 90 90;L 5 9 5 18;A 7 18 2 90 90;L 7 20 17 20;A 17 18 2 0 90;L 19 18 19 9;L 10 13 14 13"),
    /// An arrow pointing down.
    ARROW_DOWN("ArrowDown", Category.ARROWS, "arrow|down", "L 12 5 12 19;L 6 13 12 19;L 12 19 18 13"),
    /// An arrow pointing down and left: pull.
    ARROW_DOWN_LEFT("ArrowDownLeft", Category.ARROWS, "arrow|pull|incoming|diagonal", "L 18 6 6 18;L 6 18 6 11.333;L 6 18 12.667 18"),
    /// An arrow pointing left.
    ARROW_LEFT("ArrowLeft", Category.ARROWS, "arrow|left|back", "L 19 12 5 12;L 11 6 5 12;L 5 12 11 18"),
    /// Two opposite arrows: swap left and right.
    ARROW_LEFT_RIGHT("ArrowLeftRight", Category.ARROWS, "swap|exchange|horizontal|transfer", "L 4 8 20 8;L 16 4 20 8;L 20 8 16 12;L 20 16 4 16;L 8 12 4 16;L 4 16 8 20"),
    /// An arrow pointing right.
    ARROW_RIGHT("ArrowRight", Category.ARROWS, "arrow|right|forward", "L 5 12 19 12;L 13 6 19 12;L 19 12 13 18"),
    /// An arrow pointing up.
    ARROW_UP("ArrowUp", Category.ARROWS, "arrow|up", "L 12 19 12 5;L 6 11 12 5;L 12 5 18 11"),
    /// An arrow pointing up and to the right: open, or push.
    ARROW_UP_RIGHT("ArrowUpRight", Category.ARROWS, "arrow|diagonal|external|open|push", "L 6 18 18 6;L 18 6 11.333 6;L 18 6 18 12.667"),
    /// An asterisk.
    ASTERISK("Asterisk", Category.SYMBOLS, "asterisk|star|required|wildcard", "L 12 4 12 20;L 5.07 8 18.93 16;L 5.07 16 18.93 8"),
    /// An at sign.
    AT_SIGN("AtSign", Category.SYMBOLS, "at|mention|email", "C 12 12 3.5;L 15.5 8.5 15.5 13;A 18 13 2.5 0 180;L 20.5 13 20.5 12;A 12 12 8.5 55 305"),
    /// A medal with two loose ribbons: an award, license or certificate.
    AWARD("Award", Category.SYMBOLS, "award|medal|license|certificate|badge", "C 12 9.429 5.786;L 9.171 14.571 7.5 21;L 14.829 14.571 16.5 21"),
    /// A circle with a slash: not allowed.
    BAN("Ban", Category.STATUS, "ban|block|forbidden|disabled", "C 12 12 9;L 5.64 5.64 18.36 18.36"),
    /// A battery: power.
    BATTERY("Battery", Category.DEVICES, "battery|power|charge|energy", "L 5 7 16.5 7;L 18.5 9 18.5 15;L 16.5 17 5 17;L 3 15 3 9;A 5 9 2 180 90;A 16.5 9 2 270 90;A 16.5 15 2 0 90;A 5 15 2 90 90;L 21 10.5 21 13.5"),
    /// A nearly empty battery: low power.
    BATTERY_LOW("BatteryLow", Category.DEVICES, "battery|low|power|charge", "L 5 7 16.5 7;L 18.5 9 18.5 15;L 16.5 17 5 17;L 3 15 3 9;A 5 9 2 180 90;A 16.5 9 2 270 90;A 16.5 15 2 0 90;A 5 15 2 90 90;L 21 10.5 21 13.5;L 7 10.5 7 13.5"),
    /// A bell: notifications.
    BELL("Bell", Category.COMMUNICATION, "notification|alert", "A 12 10 6 180 180;L 6 10 6 15;L 18 10 18 15;L 6 15 4 17.5;L 4 17.5 20 17.5;L 20 17.5 18 15;A 12 18.5 2 30 120"),
    /// A struck-through bell: notifications off.
    BELL_OFF("BellOff", Category.COMMUNICATION, "notification|mute|silent|off", "A 12 10 6 180 180;L 6 10 6 15;L 18 10 18 15;L 6 15 4 17.5;L 4 17.5 20 17.5;L 20 17.5 18 15;A 12 18.5 2 30 120;L 4 4 20 20"),
    /// The Bluetooth rune: Bluetooth.
    BLUETOOTH("Bluetooth", Category.DEVICES, "bluetooth|wireless|pairing", "L 7 7.5 17 16.5;L 17 16.5 12 21;L 12 21 12 3;L 12 3 17 7.5;L 17 7.5 7 16.5"),
    /// A bold letter B.
    BOLD("Bold", Category.TEXT, "bold|strong|text|format", "L 6.75 3.75 6.75 20.25;L 6.75 3.75 12 3.75;A 12 7.5 3.75 270 180;L 6.75 11.25 12.75 11.25;A 12.75 15.75 4.5 270 180;L 6.75 20.25 12.75 20.25"),
    /// A ribbon with a notch: bookmark.
    BOOKMARK("Bookmark", Category.ACTIONS, "bookmark|mark|save", "A 8 5 2 180 90;L 8 3 16 3;A 16 5 2 270 90;L 18 5 18 21;L 18 21 12 16.5;L 12 16.5 6 21;L 6 21 6 5"),
    /// Curly braces: module.
    BRACES("Braces", Category.DEVELOPMENT, "braces|module|namespace|object", "L 9.464 3.123 6.927 4.391;L 6.927 4.391 6.927 10.098;L 6.927 10.098 4.391 12;L 4.391 12 6.927 13.902;L 6.927 13.902 6.927 19.609;L 6.927 19.609 9.464 20.877;L 14.536 3.123 17.073 4.391;L 17.073 4.391 17.073 10.098;L 17.073 10.098 19.609 12;L 19.609 12 17.073 13.902;L 17.073 13.902 17.073 19.609;L 17.073 19.609 14.536 20.877"),
    /// Square brackets: section.
    BRACKETS("Brackets", Category.DEVELOPMENT, "brackets|section|array|config", "L 8.83 3.757 4.391 3.757;L 4.391 3.757 4.391 20.243;L 4.391 20.243 8.83 20.243;L 15.17 3.757 19.609 3.757;L 19.609 3.757 19.609 20.243;L 19.609 20.243 15.17 20.243"),
    /// A paint brush.
    BRUSH("Brush", Category.DESIGN, "brush|paint|art|style", "L 20.49 3.51 15.18 8.82;L 13.06 6.7 17.3 10.94;L 17.3 10.94 14.47 13.77;L 14.47 13.77 10.23 9.53;L 10.23 9.53 13.06 6.7;L 10.23 9.53 7.4 12.35;L 7.4 12.35 4.93 19.07;L 4.93 19.07 11.65 16.6;L 11.65 16.6 14.47 13.77"),
    /// A bug: a defect or debugging.
    BUG("Bug", Category.DEVELOPMENT, "bug|debug|defect|issue", "L 12 8 12 8;L 17 13 17 16;L 12 21 12 21;L 7 16 7 13;A 12 13 5 180 90;A 12 13 5 270 90;A 12 16 5 0 90;A 12 16 5 90 90;A 12 8 3 180 180;L 9 3 10.3 5.5;L 15 3 13.7 5.5;L 3 13.5 7 13.5;L 17 13.5 21 13.5;L 7.5 10 4.5 7.5;L 16.5 10 19.5 7.5;L 7.5 17.5 4.5 20;L 16.5 17.5 19.5 20;L 12 11.5 12 21"),
    /// An office building.
    BUILDING("Building", Category.PLACES, "building|office|company|organization", "L 7 3 17 3;L 19 5 19 19;L 17 21 7 21;L 5 19 5 5;A 7 5 2 180 90;A 17 5 2 270 90;A 17 19 2 0 90;A 7 19 2 90 90;C 9.5 7.5 0.25;C 14.5 7.5 0.25;C 9.5 11.5 0.25;C 14.5 11.5 0.25;L 10 21 10 16.5;L 10 16.5 14 16.5;L 14 16.5 14 21"),
    /// A calendar.
    CALENDAR("Calendar", Category.TIME, "date", "L 6 5.25 18 5.25;A 18 8.25 3 270 90;L 21 8.25 21 18;A 18 18 3 0 90;L 18 21 6 21;A 6 18 3 90 90;L 3 18 3 8.25;A 6 8.25 3 180 90;L 3 10.5 21 10.5;L 7.5 3 7.5 7.5;L 16.5 3 16.5 7.5"),
    /// A calendar with a check mark: a scheduled or done date.
    CALENDAR_CHECK("CalendarCheck", Category.TIME, "calendar|scheduled|done|event", "L 5 5 19 5;L 21 7 21 19;L 19 21 5 21;L 3 19 3 7;A 5 7 2 180 90;A 19 7 2 270 90;A 19 19 2 0 90;A 5 19 2 90 90;L 3 10 21 10;L 8 3 8 7;L 16 3 16 7;L 8.5 15 11 17.5;L 11 17.5 15.5 12.5"),
    /// An i in a rounded square: a callout.
    CALLOUT("Callout", Category.TEXT, "callout|note|info|admonition", "C 12 7.875 0.188;L 7.5 3 16.5 3;A 16.5 7.5 4.5 270 90;L 21 7.5 21 16.5;A 16.5 16.5 4.5 0 90;L 16.5 21 7.5 21;A 7.5 16.5 4.5 90 90;L 3 16.5 3 7.5;A 7.5 7.5 4.5 180 90;L 12 11.25 12 16.5"),
    /// A camera: photo.
    CAMERA("Camera", Category.MEDIA, "camera|photo|picture|capture", "L 5 7 19 7;L 21 9 21 18;L 19 20 5 20;L 3 18 3 9;A 5 9 2 180 90;A 19 9 2 270 90;A 19 18 2 0 90;A 5 18 2 90 90;L 8 7 9.5 4;L 9.5 4 14.5 4;L 14.5 4 16 7;C 12 13.5 3.5"),
    /// A card with a header: type.
    CARD("Card", Category.LAYOUT, "card|type|class|struct", "L 6.845 4.391 17.155 4.391;A 17.155 6.845 2.455 270 90;L 19.609 6.845 19.609 17.155;A 17.155 17.155 2.455 0 90;L 17.155 19.609 6.845 19.609;A 6.845 17.155 2.455 90 90;L 4.391 17.155 4.391 6.845;A 6.845 6.845 2.455 180 90;L 4.391 9.464 19.609 9.464"),
    /// A check mark.
    CHECK("Check", Category.ACTIONS, "tick|done", "L 5 12 9.9 16.55;L 9.9 16.55 19 7.1"),
    /// Two check marks beside three lines: a checklist.
    CHECKLIST("Checklist", Category.ACTIONS, "checklist|list|tasks|changelist", "L 3.5 6.5 5.5 8.5;L 5.5 8.5 9.5 4.5;L 3.5 17.5 5.5 19.5;L 5.5 19.5 9.5 15.5;L 13 6.5 20.5 6.5;L 13 12 20.5 12;L 13 17.5 20.5 17.5"),
    /// Two cherries on a branched stem with a leaf: cherry-pick.
    CHERRY("Cherry", Category.DEVELOPMENT, "cherry|pick|git|fruit", "A 17 13 10 180 60;A 7 13 10 300 60;A 15 8.5 5 233 79;C 7 17 4;C 17 17 4"),
    /// A chevron pointing down.
    CHEVRON_DOWN("ChevronDown", Category.ARROWS, "chevron|down|expand", "L 6 9 12 15;L 12 15 18 9"),
    /// A chevron pointing left.
    CHEVRON_LEFT("ChevronLeft", Category.ARROWS, "chevron|left|previous", "L 15 6 9 12;L 9 12 15 18"),
    /// A chevron pointing right.
    CHEVRON_RIGHT("ChevronRight", Category.ARROWS, "chevron|right|next", "L 9 6 15 12;L 15 12 9 18"),
    /// A chevron pointing up.
    CHEVRON_UP("ChevronUp", Category.ARROWS, "chevron|up|collapse", "L 6 15 12 9;L 12 9 18 15"),
    /// A chevron up above a chevron down: select.
    CHEVRON_UP_DOWN("ChevronUpDown", Category.ARROWS, "chevron|select|dropdown|popup", "L 6 9 12 4;L 12 4 18 9;L 6 15 12 20;L 12 20 18 15"),
    /// Two chevrons pointing left: take the other side.
    CHEVRONS_LEFT("ChevronsLeft", Category.ARROWS, "chevrons|left|apply|back", "L 11.7 6 5.1 12;L 5.1 12 11.7 18;L 18.9 6 12.3 12;L 12.3 12 18.9 18"),
    /// Two chevrons pointing right: take this side.
    CHEVRONS_RIGHT("ChevronsRight", Category.ARROWS, "chevrons|right|apply|forward", "L 5.1 6 11.7 12;L 11.7 12 5.1 18;L 12.3 6 18.9 12;L 18.9 12 12.3 18"),
    /// A circle.
    CIRCLE("Circle", Category.SYMBOLS, "circle|shape|round", "C 12 12 9"),
    /// Lines of results with a cross: clear search results.
    CLEAR_RESULTS("ClearResults", Category.ACTIONS, "clear|results|search|dismiss", "L 3 4.5 19.5 4.5;L 3 10.5 13.5 10.5;L 3 16.5 9 16.5;L 13.125 14.625 19.875 21.375;L 13.125 21.375 19.875 14.625"),
    /// A clipboard: paste.
    CLIPBOARD("Clipboard", Category.ACTIONS, "clipboard|paste|board", "L 8.5 5 7 5;A 7 7 2 180 90;L 5 7 5 19;A 7 19 2 90 90;L 7 21 17 21;A 17 19 2 0 90;L 19 19 19 7;A 17 7 2 270 90;L 17 5 15.5 5;L 9.5 3 14.5 3;L 15.5 4 15.5 6;L 14.5 7 9.5 7;L 8.5 6 8.5 4;A 9.5 4 1 180 90;A 14.5 4 1 270 90;A 14.5 6 1 0 90;A 9.5 6 1 90 90"),
    /// A clipboard with a check: copied or done.
    CLIPBOARD_CHECK("ClipboardCheck", Category.ACTIONS, "clipboard|copied|done|task", "L 8.5 5 7 5;A 7 7 2 180 90;L 5 7 5 19;A 7 19 2 90 90;L 7 21 17 21;A 17 19 2 0 90;L 19 19 19 7;A 17 7 2 270 90;L 17 5 15.5 5;L 9.5 3 14.5 3;L 15.5 4 15.5 6;L 14.5 7 9.5 7;L 8.5 6 8.5 4;A 9.5 4 1 180 90;A 14.5 4 1 270 90;A 14.5 6 1 0 90;A 9.5 6 1 90 90;L 9 14 11 16;L 11 16 15 12"),
    /// A clock.
    CLOCK("Clock", Category.TIME, "time", "C 12 12 9;L 12 7 12 12;L 12 12 15.5 14"),
    /// A cross: close.
    CLOSE("Close", Category.ACTIONS, "cross|x|dismiss", "L 6 6 18 18;L 18 6 6 18"),
    /// A cloud: remote.
    CLOUD("Cloud", Category.DEVELOPMENT, "cloud|remote|online", "A 7.392 13.44 4.32 90 180;A 12 11.136 5.184 198 144;A 16.896 13.656 4.104 270 180;L 7.392 17.76 16.896 17.76"),
    /// A cloud with rain.
    CLOUD_RAIN("CloudRain", Category.NATURE, "rain|weather|cloud|storm", "A 7.5 10.5 4.5 90 178.94;A 12 8 5 203.57 144.91;A 17 11 4 268.56 181.44;L 7.5 15 17 15;L 8 18 7 21;L 12 18 11 21;L 16 18 15 21"),
    /// Angle brackets around a slash: code.
    CODE("Code", Category.DEVELOPMENT, "code|source|brackets|editor", "L 7.5 6.857 3 12;L 3 12 7.5 17.143;L 16.5 6.857 21 12;L 21 12 16.5 17.143;L 13.929 4.929 10.071 19.071"),
    /// A tapered cup with two wisps of steam: coffee or a hot drink.
    COFFEE("Coffee", Category.SYMBOLS, "coffee|cup|tea|steam|break", "L 3.643 10.714 16.5 10.714;L 3.643 10.714 5.571 19.714;L 5.571 19.714 14.571 19.714;L 14.571 19.714 16.5 10.714;A 17.143 14.314 2.829 270 180;L 7.886 6.857 9.429 4.286;L 9.429 4.286 7.886 1.714;L 12.771 6.857 14.314 4.286;L 14.314 4.286 12.771 1.714"),
    /// Stacked cards: collapse all.
    COLLAPSE_ALL("CollapseAll", Category.ARROWS, "collapse|fold|stack|cards", "L 7.333 8 16.667 8;A 16.667 10.667 2.667 270 90;L 19.333 10.667 19.333 17.333;A 16.667 17.333 2.667 0 90;L 16.667 20 7.333 20;A 7.333 17.333 2.667 90 90;L 4.667 17.333 4.667 10.667;A 7.333 10.667 2.667 180 90;L 7.333 4 16.667 4;L 8.667 14 15.333 14"),
    /// A chevron pointing down at a line: collapse downwards.
    COLLAPSE_DOWN("CollapseDown", Category.ARROWS, "collapse|panel|down", "L 18 6 12 12;L 12 12 6 6;L 6 16.5 18 16.5"),
    /// A chevron pointing left at a line: collapse to the left.
    COLLAPSE_LEFT("CollapseLeft", Category.ARROWS, "collapse|panel|left|sidebar", "L 18 18 12 12;L 12 12 18 6;L 7.5 6 7.5 18"),
    /// A chevron pointing right at a line: collapse to the right.
    COLLAPSE_RIGHT("CollapseRight", Category.ARROWS, "collapse|panel|right|sidebar", "L 6 6 12 12;L 12 12 6 18;L 16.5 6 16.5 18"),
    /// A chevron pointing up at a line: collapse upwards.
    COLLAPSE_UP("CollapseUp", Category.ARROWS, "collapse|panel|up", "L 6 18 12 12;L 12 12 18 18;L 6 7.5 18 7.5"),
    /// A node on a line: commit.
    COMMIT("Commit", Category.DEVELOPMENT, "commit|node|git|revision", "C 12 12 4.154;L 3 12 7.846 12;L 16.154 12 21 12"),
    /// A box split into two columns: compare side by side.
    COMPARE("Compare", Category.LAYOUT, "compare|diff|side|columns", "L 5.25 3.75 18.75 3.75;A 18.75 6 2.25 270 90;L 21 6 21 18;A 18.75 18 2.25 0 90;L 18.75 20.25 5.25 20.25;A 5.25 18 2.25 90 90;L 3 18 3 6;A 5.25 6 2.25 180 90;L 12 3.75 12 20.25;L 6.75 12 8.25 12;L 15.75 12 17.25 12"),
    /// A compass: explore.
    COMPASS("Compass", Category.PLACES, "explore|direction|navigation|north", "C 12 12 9;L 15.5 8.5 13.5 13.5;L 13.5 13.5 8.5 15.5;L 8.5 15.5 10.5 10.5;L 10.5 10.5 15.5 8.5"),
    /// Stacked containers on a hull: containers.
    CONTAINERS("Containers", Category.DEVELOPMENT, "containers|stack|shipping|deploy", "L 4.294 12.008 7.363 12.008;L 4.294 13.543 7.363 13.543;L 4.294 15.077 7.363 15.077;L 10.465 12.008 13.535 12.008;L 10.465 13.543 13.535 13.543;L 10.465 15.077 13.535 15.077;L 16.637 12.008 19.706 12.008;L 16.637 13.543 19.706 13.543;L 16.637 15.077 19.706 15.077;L 7.38 5.837 10.449 5.837;L 7.38 7.371 10.449 7.371;L 7.38 8.906 10.449 8.906;L 13.551 5.837 16.62 5.837;L 13.551 7.371 16.62 7.371;L 13.551 8.906 16.62 8.906;L 3 19.714 21 19.714"),
    /// A half-filled circle: appearance.
    CONTRAST("Contrast", Category.NATURE, "appearance|theme|contrast|dark|light", "C 12 12 8.25;L 12.938 4.748 12.938 19.252;A 12 12 6.45 278.36 163.28003;A 12 12 5.2 280.39 159.21997;A 12 12 3.95 283.73 152.53998;A 12 12 2.7 290.32 139.35999;A 12 12 1.45 310.29 99.41998"),
    /// Copy.
    COPY("Copy", Category.ACTIONS, "duplicate|clipboard", "L 10.826 8.478 18.652 8.478;A 18.652 10.826 2.348 270 90;L 21 10.826 21 18.652;A 18.652 18.652 2.348 0 90;L 18.652 21 10.826 21;A 10.826 18.652 2.348 90 90;L 8.478 18.652 8.478 10.826;A 10.826 10.826 2.348 180 90;L 3 15.522 3 5.348;A 5.348 5.348 2.348 180 90;L 5.348 3 15.522 3"),
    /// A chip with pins: processor.
    CPU("Cpu", Category.DEVICES, "cpu|processor|chip|hardware", "L 8 6 16 6;L 18 8 18 16;L 16 18 8 18;L 6 16 6 8;A 8 8 2 180 90;A 16 8 2 270 90;A 16 16 2 0 90;A 8 16 2 90 90;L 10.5 9.5 13.5 9.5;L 14.5 10.5 14.5 13.5;L 13.5 14.5 10.5 14.5;L 9.5 13.5 9.5 10.5;A 10.5 10.5 1 180 90;A 13.5 10.5 1 270 90;A 13.5 13.5 1 0 90;A 10.5 13.5 1 90 90;L 10 3 10 6;L 14 3 14 6;L 10 18 10 21;L 14 18 14 21;L 3 10 6 10;L 3 14 6 14;L 18 10 21 10;L 18 14 21 14"),
    /// A credit card: payment.
    CREDIT_CARD("CreditCard", Category.COMMERCE, "card|payment|pay|bank", "L 4.5 5 19.5 5;L 21.5 7 21.5 17;L 19.5 19 4.5 19;L 2.5 17 2.5 7;A 4.5 7 2 180 90;A 19.5 7 2 270 90;A 19.5 17 2 0 90;A 4.5 17 2 90 90;L 2.5 9.5 21.5 9.5;L 6 15 9 15"),
    /// Crop marks: crop an image.
    CROP("Crop", Category.DESIGN, "crop|trim|cut|image", "L 6 2.5 6 18;L 6 18 21.5 18;L 2.5 6 18 6;L 18 6 18 21.5"),
    /// A cube: function.
    CUBE("Cube", Category.DEVELOPMENT, "cube|function|method|box", "L 12 3.123 19.609 7.561;L 19.609 7.561 19.609 16.439;L 19.609 16.439 12 20.877;L 12 20.877 4.391 16.439;L 4.391 16.439 4.391 7.561;L 4.391 7.561 12 3.123;L 4.391 7.561 12 12;L 12 12 19.609 7.561;L 12 12 12 20.877"),
    /// A cylinder: database.
    DATABASE("Database", Category.DEVICES, "database|cylinder|storage|data|sql", "L 19.714 5.571 18.241 7.385;L 18.241 7.385 14.384 8.506;L 14.384 8.506 9.616 8.506;L 9.616 8.506 5.759 7.385;L 5.759 7.385 4.286 5.571;L 4.286 5.571 5.759 3.758;L 5.759 3.758 9.616 2.637;L 9.616 2.637 14.384 2.637;L 14.384 2.637 18.241 3.758;L 18.241 3.758 19.714 5.571;L 19.714 18.429 19.337 19.382;L 19.337 19.382 18.241 20.242;L 18.241 20.242 16.534 20.925;L 16.534 20.925 14.384 21.363;L 14.384 21.363 12 21.514;L 12 21.514 9.616 21.363;L 9.616 21.363 7.466 20.925;L 7.466 20.925 5.759 20.242;L 5.759 20.242 4.663 19.382;L 4.663 19.382 4.286 18.429;L 4.286 5.571 4.286 18.429;L 19.714 5.571 19.714 18.429"),
    /// A chevron over indented lines: collapsible details.
    DETAILS("Details", Category.TEXT, "details|collapse|disclosure|toggle", "L 3.75 3 7.5 6.75;L 7.5 6.75 3.75 10.5;L 11.25 6.75 21 6.75;L 11.25 15 21 15;L 11.25 20.25 18 20.25"),
    /// Two boxes joined by a line: a diagram.
    DIAGRAM("Diagram", Category.DEVELOPMENT, "diagram|flowchart|chart|graph", "L 4.875 3 10.875 3;A 10.875 4.875 1.875 270 90;L 12.75 4.875 12.75 8.625;A 10.875 8.625 1.875 0 90;L 10.875 10.5 4.875 10.5;A 4.875 8.625 1.875 90 90;L 3 8.625 3 4.875;A 4.875 4.875 1.875 180 90;L 13.125 13.5 19.125 13.5;A 19.125 15.375 1.875 270 90;L 21 15.375 21 19.125;A 19.125 19.125 1.875 0 90;L 19.125 21 13.125 21;A 13.125 19.125 1.875 90 90;L 11.25 19.125 11.25 15.375;A 13.125 15.375 1.875 180 90;L 7.875 10.5 7.875 17.25;L 7.875 17.25 11.25 17.25"),
    /// A long line between two short ones: a divider.
    DIVIDER("Divider", Category.TEXT, "divider|separator|rule|horizontal", "L 3 12 21 12;L 6.75 5.25 17.25 5.25;L 6.75 18.75 17.25 18.75"),
    /// A dollar sign: money or price.
    DOLLAR_SIGN("DollarSign", Category.COMMERCE, "dollar|money|price|currency", "L 12 3 12 21;L 17 6.5 10 6.5;A 10 9.25 2.75 90 180;L 10 12 14 12;A 14 14.75 2.75 -90 180;L 14 17.5 7 17.5"),
    /// Download.
    DOWNLOAD("Download", Category.ACTIONS, "save", "L 12 4 12 15;L 7 10 12 15;L 12 15 17 10;L 4 15 4 18;A 6 18 2 90 90;L 6 20 18 20;A 18 18 2 0 90;L 20 18 20 15"),
    /// An arrow dropping onto a line: download.
    DOWNLOAD_LINE("DownloadLine", Category.ACTIONS, "download|save|fetch|pull", "L 12 4 12 15.636;L 12 15.636 7.636 11.273;L 12 15.636 16.364 11.273;L 4.727 20 19.273 20"),
    /// A water drop.
    DROPLET("Droplet", Category.NATURE, "water|drop|liquid|humidity", "A 12 14.5 6.5 327.2 245.59998;L 17.46 10.98 12 2.5;L 6.54 10.98 12 2.5"),
    /// A pencil: edit.
    EDIT("Edit", Category.ACTIONS, "pencil|write", "L 4 20 5 15.5;L 5 15.5 16 4.5;L 4 20 8.5 19;L 8.5 19 19.5 8;A 17.75 6.25 2.47 225 180;L 13.5 7 17 10.5"),
    /// An eraser: clear or erase.
    ERASER("Eraser", Category.DESIGN, "eraser|erase|clear|remove", "L 3 14 11.49 5.51;L 11.49 5.51 17.14 11.17;L 17.14 11.17 8.66 19.66;L 8.66 19.66 3 14;L 6.54 10.46 12.19 16.12;L 8.66 19.66 21 19.66"),
    /// A cross in a circle: error.
    ERROR("Error", Category.STATUS, "cross|circle|failure", "C 12 12 9;L 9 9 15 15;L 15 9 9 15"),
    /// Arrows to opposite corners: expand.
    EXPAND("Expand", Category.ARROWS, "fullscreen|maximize|enlarge", "L 14.25 9.75 19.5 4.5;L 15 4.5 19.5 4.5;L 19.5 4.5 19.5 9;L 9.75 14.25 4.5 19.5;L 9 19.5 4.5 19.5;L 4.5 19.5 4.5 15"),
    /// A card with a plus under a back layer: expand all.
    EXPAND_ALL("ExpandAll", Category.ARROWS, "expand|all|unfold|open", "L 6.75 7.5 17.25 7.5;A 17.25 10.5 3 270 90;L 20.25 10.5 20.25 18;A 17.25 18 3 0 90;L 17.25 21 6.75 21;A 6.75 18 3 90 90;L 3.75 18 3.75 10.5;A 6.75 10.5 3 180 90;L 6.75 3 17.25 3;L 8.25 14.25 15.75 14.25;L 12 10.5 12 18"),
    /// Open externally.
    EXTERNAL_LINK("ExternalLink", Category.ACTIONS, "open|link", "L 12 5 6 5;A 6 7 2 180 90;L 4 7 4 17;A 6 17 2 90 90;L 6 19 16 19;A 16 17 2 0 90;L 18 17 18 12;L 10 13 20 3;L 14 3 20 3;L 20 3 20 9"),
    /// An eye: show.
    EYE("Eye", Category.ACTIONS, "show|visible|view", "A 12 16.8 10.2 208.072 123.856;A 12 7.2 10.2 28.072 123.855995;C 12 12 2.4"),
    /// A struck-out eye: hide.
    EYE_OFF("EyeOff", Category.ACTIONS, "hide|hidden", "A 12 15.69 10.19 201.23 137.54;A 12 8.31 10.19 21.23 137.54001;C 12 12 3;L 4 4 20 20"),
    /// Two triangles pointing right: fast forward.
    FAST_FORWARD("FastForward", Category.MEDIA, "forward|fast|seek", "L 3 5.5 12 12;L 12 12 3 18.5;L 3 18.5 3 5.5;L 12 5.5 21 12;L 21 12 12 18.5;L 12 18.5 12 5.5"),
    /// A file.
    FILE("File", Category.FILES, "document", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90"),
    /// A file with a zipper: an archive.
    FILE_ARCHIVE("FileArchive", Category.FILES, "file|archive|zip|compressed", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 10 7 0.25;C 12 9 0.25;C 10 11 0.25;L 10.5 13.5 11.5 13.5;L 13 15 13 16.5;L 11.5 18 10.5 18;L 9 16.5 9 15;A 10.5 15 1.5 180 90;A 11.5 15 1.5 270 90;A 11.5 16.5 1.5 0 90;A 10.5 16.5 1.5 90 90"),
    /// A file with a music note: audio.
    FILE_AUDIO("FileAudio", Category.FILES, "file|audio|music|sound", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 11 17 1.5;L 12.5 17 12.5 11;L 12.5 11 15.5 12.5"),
    /// A file with two rows of dots: a binary or library.
    FILE_BINARY("FileBinary", Category.FILES, "file|binary|executable|library", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 8.625 11.625 0.375;C 12 11.625 0.375;C 15.375 11.625 0.375;C 8.625 15.75 0.375;C 12 15.75 0.375;C 15.375 15.75 0.375"),
    /// A file with angle brackets: source code.
    FILE_CODE("FileCode", Category.FILES, "file|code|source|program", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 10 12 8 14.5;L 8 14.5 10 17;L 14 12 16 14.5;L 16 14.5 14 17"),
    /// A file with a gear: configuration.
    FILE_CONFIG("FileConfig", Category.FILES, "file|config|settings|gear", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 12 14.5 2.5;L 14.5 14.5 15.75 14.5;L 13.77 16.27 14.65 17.15;L 12 17 12 18.25;L 10.23 16.27 9.35 17.15;L 9.5 14.5 8.25 14.5;L 10.23 12.73 9.35 11.85;L 12 12 12 10.75;L 13.77 12.73 14.65 11.85"),
    /// A file with two key and value rows: data.
    FILE_DATA("FileData", Category.FILES, "file|data|keys|values", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 9 12.5 0.25;L 11.5 12.5 15.5 12.5;C 9 16.5 0.25;L 11.5 16.5 14 16.5"),
    /// A file with plus and minus signs: a diff or patch.
    FILE_DIFF("FileDiff", Category.FILES, "file|diff|patch|changes", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 9.5 11.5 14.5 11.5;L 12 9 12 14;L 9.5 17 14.5 17"),
    /// A file with stacked containers on a hull: Docker.
    FILE_DOCKER("FileDocker", Category.FILES, "file|docker|container|compose", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 10.5 12 0.25;C 13.5 12 0.25;C 9 15 0.25;C 12 15 0.25;C 15 15 0.25;L 8 18 16 18"),
    /// A file with a letter A: a font.
    FILE_FONT("FileFont", Category.FILES, "file|font|typeface|type", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 8.5 18 12 11;L 12 11 15.5 18;L 10 15.5 14 15.5"),
    /// A file with a branch graph: a Git file.
    FILE_GIT("FileGit", Category.FILES, "file|git|branch|ignore", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 9.5 10 9.5 15;C 14 12 1.5;C 9.5 16.5 1.5;A 11 13.5 3 0 90"),
    /// A file with mountains and a sun: an image.
    FILE_IMAGE("FileImage", Category.FILES, "file|image|picture|photo", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 8 17.5 11 14.5;L 11 14.5 13 16.5;L 13 16.5 14 15.5;L 14 15.5 16 17.5;C 14 12 0.25"),
    /// A file with a letter i: a readme.
    FILE_INFO("FileInfo", Category.FILES, "file|readme|info|about", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 12 10.5 0.25;L 11 13.5 12 13.5;L 12 13.5 12 17.5;L 10.5 17.5 13.5 17.5"),
    /// A file with curly braces: JSON.
    FILE_JSON("FileJson", Category.FILES, "file|json|braces|data", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 10.5 11.5 9.5 12;L 9.5 12 9.5 13.5;L 9.5 13.5 8.5 14.5;L 8.5 14.5 9.5 15.5;L 9.5 15.5 9.5 17;L 9.5 17 10.5 17.5;L 13.5 11.5 14.5 12;L 14.5 12 14.5 13.5;L 14.5 13.5 15.5 14.5;L 15.5 14.5 14.5 15.5;L 14.5 15.5 14.5 17;L 14.5 17 13.5 17.5"),
    /// A file with a key: environment variables or secrets.
    FILE_KEY("FileKey", Category.FILES, "file|key|env|secret", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 10 12.5 2;L 11.4 13.9 15.5 18;L 14 16.5 15.5 15"),
    /// A file with a ribboned badge: a license.
    FILE_LICENSE("FileLicense", Category.FILES, "file|license|badge|legal", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 12 13 2.5;L 10.5 15 9.5 18;L 13.5 15 14.5 18"),
    /// A file with a padlock: a lock file, certificate or key.
    FILE_LOCK("FileLock", Category.FILES, "file|lock|certificate|secure", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;A 12 12 2 180 180;L 10 12 10 13.5;L 14 12 14 13.5;L 9.5 13.5 14.5 13.5;L 15.5 14.5 15.5 17;L 14.5 18 9.5 18;L 8.5 17 8.5 14.5;A 9.5 14.5 1 180 90;A 14.5 14.5 1 270 90;A 14.5 17 1 0 90;A 9.5 17 1 90 90"),
    /// A file with a hash sign: Markdown.
    FILE_MARKDOWN("FileMarkdown", Category.FILES, "file|markdown|hash|heading", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 11 11 10.25 18;L 14.25 11 13.5 18;L 8.25 13 16 13;L 8 16 15.75 16"),
    /// A file with an arrow pointing out: open a file.
    FILE_OPEN("FileOpen", Category.FILES, "file|open|external", "L 6.75 3 14.25 3;L 14.25 3 19.5 8.25;L 19.5 8.25 19.5 18.75;A 17.25 18.75 2.25 0 90;L 17.25 21 6.75 21;A 6.75 18.75 2.25 90 90;L 4.5 18.75 4.5 5.25;A 6.75 5.25 2.25 180 90;L 8.25 17.25 15 10.5;L 10.5 10.5 15 10.5;L 15 10.5 15 15"),
    /// A file with a cube: a package manifest.
    FILE_PACKAGE("FilePackage", Category.FILES, "file|package|manifest|dependencies", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 12 11 15 12.75;L 15 12.75 15 16.25;L 15 16.25 12 18;L 12 18 9 16.25;L 9 16.25 9 12.75;L 9 12.75 12 11;L 9 12.75 12 14.5;L 12 14.5 15 12.75;L 12 14.5 12 18"),
    /// A file with a plus: new file.
    FILE_PLUS("FilePlus", Category.FILES, "file|new|add|create", "L 6.75 3 14.25 3;L 14.25 3 19.5 8.25;L 19.5 8.25 19.5 18.75;A 17.25 18.75 2.25 0 90;L 17.25 21 6.75 21;A 6.75 18.75 2.25 90 90;L 4.5 18.75 4.5 5.25;A 6.75 5.25 2.25 180 90;L 8.625 13.5 15.375 13.5;L 12 10.125 12 16.875"),
    /// A file with a magnifier: search in files.
    FILE_SEARCH("FileSearch", Category.FILES, "file|search|find|lookup", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;C 11.5 13.5 2.5;L 13.3 15.3 15.5 17.5"),
    /// A file with a lab flask: a test file.
    FILE_TEST("FileTest", Category.FILES, "file|test|spec|flask", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 10.5 9.5 13.5 9.5;L 11 9.5 11 12.2;L 13 9.5 13 12.2;L 11 12.2 8.394 16.977;A 9.3 17.4 1 90 115;L 9.3 18.4 14.7 18.4;A 14.7 17.4 1 335 115;L 15.606 16.977 13 12.2"),
    /// A file with a prompt: a shell script.
    FILE_SHELL("FileShell", Category.FILES, "file|shell|script|terminal", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 8.5 12 11 14.5;L 11 14.5 8.5 17;L 12.5 17 15.5 17"),
    /// A file with lines of text: a document or log.
    FILE_TEXT("FileText", Category.FILES, "file|text|document|log", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 8.25 9.75 15.75 9.75;L 8.25 13.5 15.75 13.5;L 8.25 17.25 13.125 17.25"),
    /// A file with a play triangle: video.
    FILE_VIDEO("FileVideo", Category.FILES, "file|video|movie|media", "A 9.375 7.5 4.5 180 90;L 9.375 3 14.85 3;L 14.85 3 19.125 7.275;L 19.125 7.275 19.125 16.5;A 14.625 16.5 4.5 0 90;L 14.625 21 9.375 21;A 9.375 16.5 4.5 90 90;L 4.875 16.5 4.875 7.5;A 19.35 2.775 4.5 90 90;L 10 11.5 15.5 14.5;L 15.5 14.5 10 17.5;L 10 17.5 10 11.5"),
    /// Two stacked sheets: files.
    FILES("Files", Category.FILES, "documents|pages|explorer", "L 11.667 7.667 17.667 7.667;A 17.667 10.333 2.667 270 90;L 20.333 10.333 20.333 18.333;A 17.667 18.333 2.667 0 90;L 17.667 21 11.667 21;A 11.667 18.333 2.667 90 90;L 9 18.333 9 10.333;A 11.667 10.333 2.667 180 90;L 12.667 12.667 16.667 12.667;L 12.667 16.333 15 16.333;A 6.333 5.667 2.667 180 90;L 6.333 3 15.667 3;L 3.667 5.667 3.667 16.333"),
    /// A film strip: film.
    FILM("Film", Category.MEDIA, "film|movie|cinema|reel", "L 5 3 19 3;L 21 5 21 19;L 19 21 5 21;L 3 19 3 5;A 5 5 2 180 90;A 19 5 2 270 90;A 19 19 2 0 90;A 5 19 2 90 90;L 7.5 3 7.5 21;L 16.5 3 16.5 21;L 3 7.5 7.5 7.5;L 3 12 7.5 12;L 3 16.5 7.5 16.5;L 16.5 7.5 21 7.5;L 16.5 12 21 12;L 16.5 16.5 21 16.5"),
    /// A funnel: filter.
    FILTER("Filter", Category.ACTIONS, "funnel", "L 3 4.5 21 4.5;L 3 4.5 9.75 12.75;L 21 4.5 14.25 12.75;L 9.75 12.75 9.75 20.25;L 14.25 12.75 14.25 18;L 14.25 18 9.75 20.25"),
    /// A flag: mark or report.
    FLAG("Flag", Category.PLACES, "flag|report|mark|milestone", "L 5 3 5 21;L 5 4 19 4;L 19 4 16 8.5;L 16 8.5 19 13;L 19 13 5 13"),
    /// A flame: fire, hot or trending.
    FLAME("Flame", Category.NATURE, "fire|hot|trending|burn", "A 12 15 6 -15 210;L 17.8 13.45 11 2.5;L 6.2 13.45 11 2.5;A 12 17 2.5 332.96 234.07999;L 14.23 15.86 12 11.5;L 9.77 15.86 12 11.5"),
    /// A conical lab flask: tests or experiments.
    FLASK("Flask", Category.DEVELOPMENT, "flask|test|spec|experiment|beaker", "L 8.5 3 15.5 3;L 10 3 10 8.5;L 14 3 14 8.5;L 10 8.5 4.748 18.035;A 6.5 19 2 90 118.84599;L 6.5 21 17.5 21;A 17.5 19 2 331.154 118.84601;L 19.252 18.035 14 8.5;L 6.144 15.5 17.856 15.5"),
    /// A card floating in a window: dialog.
    FLOATING_WINDOW("FloatingWindow", Category.LAYOUT, "dialog|modal|popup|window", "L 6.462 4.385 17.538 4.385;A 17.538 7.846 3.462 270 90;L 21 7.846 21 16.154;A 17.538 16.154 3.462 0 90;L 17.538 19.615 6.462 19.615;A 6.462 16.154 3.462 90 90;L 3 16.154 3 7.846;A 6.462 7.846 3.462 180 90;L 8.885 9.231 15.115 9.231;A 15.115 10.962 1.731 270 90;L 16.846 10.962 16.846 13.731;A 15.115 13.731 1.731 0 90;L 15.115 15.462 8.885 15.462;A 8.885 13.731 1.731 90 90;L 7.154 13.731 7.154 10.962;A 8.885 10.962 1.731 180 90"),
    /// A folder.
    FOLDER("Folder", Category.FILES, "directory", "L 3.75 16.05 3.75 7.95;A 6.15 7.95 2.4 180 90;L 6.15 5.55 9.75 5.55;L 9.75 5.55 11.55 7.95;L 11.55 7.95 17.85 7.95;A 17.85 10.35 2.4 270 90;L 20.25 10.35 20.25 16.05;A 17.85 16.05 2.4 0 90;L 17.85 18.45 6.15 18.45;A 6.15 16.05 2.4 90 90"),
    /// An open folder with its front tipped forward.
    FOLDER_OPEN("FolderOpen", Category.FILES, "folder|open|directory|expanded", "L 3.75 16.05 3.75 7.95;A 6.15 7.95 2.4 180 90;L 6.15 5.55 9.75 5.55;L 9.75 5.55 11.55 7.95;L 11.55 7.95 17.85 7.95;A 17.85 10.35 2.4 270 90;L 20.25 10.35 20.25 11.55;L 7.05 11.55 20.55 11.55;L 20.55 11.55 17.85 18.45;L 17.85 18.45 6.15 18.45;A 6.15 16.05 2.4 90 90;L 7.05 11.55 4.23 17.55"),
    /// A folder with a plus sign: new folder.
    FOLDER_PLUS("FolderPlus", Category.FILES, "folder|new|add|directory", "A 5.077 6.462 2.077 180 90;L 5.077 4.385 9.231 4.385;L 9.231 4.385 12 7.154;L 12 7.154 18.923 7.154;A 18.923 9.231 2.077 270 90;L 21 9.231 21 17.538;A 18.923 17.538 2.077 0 90;L 18.923 19.615 5.077 19.615;A 5.077 17.538 2.077 90 90;L 3 17.538 3 6.462;L 8.885 13.385 15.115 13.385;L 12 10.269 12 16.5"),
    /// A stack of folders: a box under two shorter layers.
    FOLDERS("Folders", Category.FILES, "folders|stack|project|workspace", "L 6.15 10.95 17.85 10.95;A 17.85 13.35 2.4 270 90;L 20.25 13.35 20.25 16.05;A 17.85 16.05 2.4 0 90;L 17.85 18.45 6.15 18.45;A 6.15 16.05 2.4 90 90;L 3.75 16.05 3.75 13.35;A 6.15 13.35 2.4 180 90;L 6.15 7.95 17.85 7.95;L 8.55 5.55 15.45 5.55"),
    /// A letter A: a font.
    FONT("Font", Category.TEXT, "font|typeface|letter|type", "L 3.643 19.714 12 3.643;L 12 3.643 20.357 19.714;L 7.5 13.929 16.5 13.929"),
    /// Indented lines: format code.
    FORMAT("Format", Category.TEXT, "format|indent|lines|prettify", "L 3.643 6.214 17.786 6.214;L 8.786 10.071 20.357 10.071;L 8.786 13.929 16.5 13.929;L 3.643 17.786 12.643 17.786"),
    /// A gear: settings.
    GEAR("Gear", Category.ACTIONS, "settings|cog|preferences|gear", "L 18.295 10.489 20.92 10.802;L 20.92 10.802 20.92 13.198;L 20.92 13.198 18.295 13.511;L 18.295 13.511 17.52 15.382;L 17.52 15.382 19.155 17.46;L 19.155 17.46 17.46 19.155;L 17.46 19.155 15.382 17.52;L 15.382 17.52 13.511 18.295;L 13.511 18.295 13.198 20.92;L 13.198 20.92 10.802 20.92;L 10.802 20.92 10.489 18.295;L 10.489 18.295 8.618 17.52;L 8.618 17.52 6.54 19.155;L 6.54 19.155 4.845 17.46;L 4.845 17.46 6.48 15.382;L 6.48 15.382 5.705 13.511;L 5.705 13.511 3.08 13.198;L 3.08 13.198 3.08 10.802;L 3.08 10.802 5.705 10.489;L 5.705 10.489 6.48 8.618;L 6.48 8.618 4.846 6.54;L 4.846 6.54 6.54 4.845;L 6.54 4.845 8.618 6.48;L 8.618 6.48 10.489 5.705;L 10.489 5.705 10.802 3.08;L 10.802 3.08 13.198 3.08;L 13.198 3.08 13.511 5.705;L 13.511 5.705 15.382 6.48;L 15.382 6.48 17.46 4.846;L 17.46 4.846 19.155 6.54;L 19.155 6.54 17.52 8.618;L 17.52 8.618 18.295 10.489;C 12 12 2.526"),
    /// A gift box: a present or reward.
    GIFT("Gift", Category.COMMERCE, "gift|present|reward|bonus", "L 4.5 8 19.5 8;L 21 9.5 21 11;L 19.5 12.5 4.5 12.5;L 3 11 3 9.5;A 4.5 9.5 1.5 180 90;A 19.5 9.5 1.5 270 90;A 19.5 11 1.5 0 90;A 4.5 11 1.5 90 90;L 5 12.5 5 19;A 7 19 2 90 90;L 7 21 17 21;A 17 19 2 0 90;L 19 19 19 12.5;L 12 8 12 21;A 9.5 5.5 2.5 90 180;L 9.5 3 12 8;A 14.5 5.5 2.5 -90 180;L 14.5 3 12 8"),
    /// Two commits joined by a curve: a Git branch.
    GIT_BRANCH("GitBranch", Category.DEVELOPMENT, "git|branch|merge|version", "L 6 3 6 15;C 18 6 3;C 6 18 3;A 9 9 9 0 90"),
    /// A circle on a vertical line: a Git commit.
    GIT_COMMIT("GitCommit", Category.DEVELOPMENT, "git|commit|revision|version", "L 12 3 12 9;C 12 12 3;L 12 15 12 21"),
    /// Two commits linked by opposing arrows: compare branches or commits.
    GIT_COMPARE("GitCompare", Category.DEVELOPMENT, "git|compare|diff|changes", "C 6 6 3;C 18 18 3;L 13 6 15 6;A 15 9 3 270 90;L 18 9 18 15;L 15 4 13 6;L 13 6 15 8;L 6 9 6 15;A 9 15 3 90 90;L 9 18 11 18;L 9 16 11 18;L 11 18 9 20"),
    /// Two branches joining into a single stem: a fork or worktree.
    GIT_FORK("GitFork", Category.DEVELOPMENT, "git|fork|worktree|branch", "C 6 6 3;C 18 6 3;C 12 18 3;A 9 9 3 90 90;A 15 9 3 0 90;L 9 12 15 12;L 12 12 12 15"),
    /// A branch curving back into the main line: a Git merge.
    GIT_MERGE("GitMerge", Category.DEVELOPMENT, "git|merge|branch|combine", "C 6 6 3;L 6 9 6 21;C 18 18 3;A 15 9 9 90 90"),
    /// Two branches with an arrow pointing to the main branch: a pull request.
    GIT_PULL_REQUEST("GitPullRequest", Category.DEVELOPMENT, "git|pull|request|pr|merge", "C 6 6 3;L 6 9 6 15;C 6 18 3;C 18 18 3;L 18 9 18 15;A 15 9 3 270 90;L 13 6 15 6;L 15 4 13 6;L 13 6 15 8"),
    /// A globe: web.
    GLOBE("Globe", Category.PLACES, "web|internet|browser|world", "C 12 12 9;A 3.492 12 12.385 313.39 93.21997;A 20.508 12 12.385 133.39 93.22;L 3 12 21 12"),
    /// Two rows of dots: drag handle.
    GRIP_HORIZONTAL("GripHorizontal", Category.ACTIONS, "grip|drag|handle|reorder", "C 5 9 0.25;C 12 9 0.25;C 19 9 0.25;C 5 15 0.25;C 12 15 0.25;C 19 15 0.25"),
    /// Two columns of dots: drag handle.
    GRIP_VERTICAL("GripVertical", Category.ACTIONS, "grip|drag|handle|reorder", "C 9 5 0.25;C 15 5 0.25;C 9 12 0.25;C 15 12 0.25;C 9 19 0.25;C 15 19 0.25"),
    /// A hammer: build or tools.
    HAMMER("Hammer", Category.DEVELOPMENT, "hammer|build|tool|compile", "A 11.992 4.2 1.25 225 90;L 11.108 3.316 8.987 5.438;A 9.871 6.322 1.25 135 90;L 12.876 3.316 19.558 10;L 8.987 7.206 15.669 13.888;L 19.558 10 20.725 13.499;L 15.669 13.888 19.17 15.054;L 20.725 13.499 19.17 15.054;L 11.639 9.857 3.861 17.635;L 14.467 12.686 6.689 20.464;A 5.275 19.05 2 45 180"),
    /// A drive box: disk storage.
    HARD_DRIVE("HardDrive", Category.DEVICES, "drive|disk|storage|hardware", "L 3 14 6 5;L 6 5 18 5;L 18 5 21 14;L 5 12 19 12;L 21 14 21 18;L 19 20 5 20;L 3 18 3 14;A 5 14 2 180 90;A 19 14 2 270 90;A 19 18 2 0 90;A 5 18 2 90 90;C 7 16 0.25;C 10.5 16 0.25"),
    /// A number sign.
    HASH("Hash", Category.SYMBOLS, "hash|number|pound|channel", "L 10.154 4 8.308 20;L 16.308 4 14.462 20;L 4.615 8.923 20 8.923;L 4 15.077 19.385 15.077"),
    /// An H with a 1: first-level heading.
    HEADING1("Heading1", Category.TEXT, "heading|title|h1", "L 3.75 3.75 3.75 20.25;L 11.25 3.75 11.25 20.25;L 3.75 12 11.25 12;L 18 11.25 18 20.25;L 15.75 13.5 18 11.25"),
    /// An H with a 2: second-level heading.
    HEADING2("Heading2", Category.TEXT, "heading|subtitle|h2", "L 3.75 3.75 3.75 20.25;L 11.25 3.75 11.25 20.25;L 3.75 12 11.25 12;A 18 13.5 2.25 180 225;L 19.591 15.091 15.75 20.25;L 15.75 20.25 20.625 20.25"),
    /// An H with a 3: third-level heading.
    HEADING3("Heading3", Category.TEXT, "heading|section|h3", "L 3.75 3.75 3.75 20.25;L 11.25 3.75 11.25 20.25;L 3.75 12 11.25 12;A 18 13.5 2.25 180 270;A 18 18 2.25 270 270"),
    /// A pair of headphones: listening.
    HEADPHONES("Headphones", Category.MEDIA, "headphones|audio|listen|headset", "A 12 13 8.5 180 180;L 5.5 13 6 13;L 8 15 8 18;L 6 20 5.5 20;L 3.5 18 3.5 15;A 5.5 15 2 180 90;A 6 15 2 270 90;A 6 18 2 0 90;A 5.5 18 2 90 90;L 18 13 18.5 13;L 20.5 15 20.5 18;L 18.5 20 18 20;L 16 18 16 15;A 18 15 2 180 90;A 18.5 15 2 270 90;A 18.5 18 2 0 90;A 18 18 2 90 90"),
    /// A heart: favorite.
    HEART("Heart", Category.SYMBOLS, "favorite|like", "A 7.8 9 4.2 140 220;A 16.2 9 4.2 180 220;L 4.58 11.7 12 19.5;L 19.42 11.7 12 19.5"),
    /// A question mark in a circle: help.
    HELP("Help", Category.STATUS, "question", "C 12 12 9;A 12 9.5 2.8 180 225;L 13.98 11.48 12 13.2;L 12 13.2 12 13.8;C 12 17 0.25"),
    /// A letter A over a line: highlighted text.
    HIGHLIGHT("Highlight", Category.TEXT, "highlight|mark|text|color", "L 6 15.75 12 3;L 12 3 18 15.75;L 8.625 10.125 15.375 10.125;L 3 20.625 21 20.625"),
    /// A clock with a backward arrow: history.
    HISTORY("History", Category.TIME, "history|log|recent|time", "A 12 12 8.5 225 315;L 5.99 5.99 3.5 8.175;L 3.5 8.175 3.5 3.539;L 3.5 8.175 8.136 8.175;L 12 7.325 12 12;L 12 12 15.825 14.55"),
    /// A house: home.
    HOME("Home", Category.PLACES, "house", "L 3 11 12 3.5;L 12 3.5 21 11;L 5 10 5 19;A 7 19 2 90 90;L 7 21 17 21;A 17 19 2 0 90;L 19 19 19 10;L 10 21 10 15;L 10 15 14 15;L 14 15 14 21"),
    /// An hourglass: waiting.
    HOURGLASS("Hourglass", Category.TIME, "hourglass|wait|loading|time", "L 5.5 3 18.5 3;L 5.5 21 18.5 21;L 7 3 7 7;L 7 7 12 12;L 12 12 17 7;L 17 7 17 3;L 7 21 7 17;L 7 17 12 12;L 12 12 17 17;L 17 17 17 21"),
    /// A file struck through: ignored files.
    IGNORED_FILES("IgnoredFiles", Category.FILES, "ignored|file|hidden|exclude", "L 7.5 3 16.5 3;A 16.5 5.25 2.25 270 90;L 18.75 5.25 18.75 18.75;A 16.5 18.75 2.25 0 90;L 16.5 21 7.5 21;A 7.5 18.75 2.25 90 90;L 5.25 18.75 5.25 5.25;A 7.5 5.25 2.25 180 90;L 2.25 20.25 21.75 3.75"),
    /// Mountains and a sun in a frame: an image.
    IMAGE("Image", Category.MEDIA, "image|picture|photo|landscape", "L 5.488 3.643 18.512 3.643;A 18.512 6.131 2.488 270 90;L 21 6.131 21 17.869;A 18.512 17.869 2.488 0 90;L 18.512 20.357 5.488 20.357;A 5.488 17.869 2.488 90 90;L 3 17.869 3 6.131;A 5.488 6.131 2.488 180 90;L 3 18.429 9.429 11.357;L 9.429 11.357 14.571 16.5;L 14.571 16.5 17.143 13.929;L 17.143 13.929 21 17.786;C 15.857 8.143 0.622"),
    /// A tray with a slot: inbox.
    INBOX("Inbox", Category.COMMUNICATION, "inbox|tray|messages|received", "L 5 4 19 4;L 21 6 21 18;L 19 20 5 20;L 3 18 3 6;A 5 6 2 180 90;A 19 6 2 270 90;A 19 18 2 0 90;A 5 18 2 90 90;L 3 13 8 13;L 8 13 9.5 15.5;L 9.5 15.5 14.5 15.5;L 14.5 15.5 16 13;L 16 13 21 13"),
    /// Lines with an arrow pointing right: indent.
    INDENT("Indent", Category.TEXT, "indent|increase|text|tab", "L 4 5 20 5;L 11 10 20 10;L 11 14 20 14;L 4 19 20 19;L 4 9 7 12;L 7 12 4 15"),
    /// An infinity sign.
    INFINITY("Infinity", Category.SYMBOLS, "infinity|infinite|loop|unlimited", "A 7.05 12 3.5 45 270;A 16.95 12 3.5 225 270;L 9.525 9.525 14.475 14.475;L 9.525 14.475 14.475 9.525"),
    /// An i in a circle: information.
    INFO("Info", Category.STATUS, "information|about", "C 12 12 9;L 12 11.182 12 16.5;C 12 8.318 0.205"),
    /// A letter i: information or a readme.
    INFO_LETTER("InfoLetter", Category.STATUS, "information|readme|letter", "C 12 4.286 0.954;L 9.429 10.071 12 10.071;L 12 10.071 12 19.714;L 8.786 19.714 15.214 19.714"),
    /// A cross between two bars: inline math.
    INLINE_MATH("InlineMath", Category.TEXT, "math|inline|formula|variable", "L 3.75 3.75 3.75 20.25;L 20.25 3.75 20.25 20.25;L 8.25 8.25 15.75 15.75;L 15.75 8.25 8.25 15.75"),
    /// A slanted letter I: italic.
    ITALIC("Italic", Category.TEXT, "italic|emphasis|text|format", "L 10.5 3.75 18 3.75;L 6 20.25 13.5 20.25;L 14.25 3.75 9.75 20.25"),
    /// A key with one tooth: a password, secret or access.
    KEY("Key", Category.ACCOUNT, "key|password|access|secret|env", "C 8.143 8.143 4.114;L 11.1 11.1 19.714 19.714;L 16.5 16.5 19.071 13.929"),
    /// Two rows of a dot and a line: keys and values.
    KEY_VALUE("KeyValue", Category.DEVELOPMENT, "keys|values|data|properties", "C 4.929 8.143 0.954;C 4.929 16.5 0.954;L 10.714 8.143 19.714 8.143;L 10.714 16.5 17.143 16.5"),
    /// A keyboard: shortcuts.
    KEYBOARD("Keyboard", Category.DEVICES, "keyboard|shortcuts|keys|keybindings", "L 6 5.4 18 5.4;A 18 8.4 3 270 90;L 21 8.4 21 15.6;A 18 15.6 3 0 90;L 18 18.6 6 18.6;A 6 15.6 3 90 90;L 3 15.6 3 8.4;A 6 8.4 3 180 90;L 6.45 8.85 6.75 8.85;L 6.45 9.15 6.75 9.15;L 10.05 8.85 10.35 8.85;L 10.05 9.15 10.35 9.15;L 13.65 8.85 13.95 8.85;L 13.65 9.15 13.95 9.15;L 17.25 8.85 17.55 8.85;L 17.25 9.15 17.55 9.15;L 6.45 11.85 6.75 11.85;L 6.45 12.15 6.75 12.15;L 10.05 11.85 10.35 11.85;L 10.05 12.15 10.35 12.15;L 13.65 11.85 13.95 11.85;L 13.65 12.15 13.95 12.15;L 17.25 11.85 17.55 11.85;L 17.25 12.15 17.55 12.15;L 8.4 15.6 15.6 15.6"),
    /// An open laptop: computer.
    LAPTOP("Laptop", Category.DEVICES, "laptop|computer|notebook|device", "L 6 5 18 5;L 20 7 20 14;L 18 16 6 16;L 4 14 4 7;A 6 7 2 180 90;A 18 7 2 270 90;A 18 14 2 0 90;A 6 14 2 90 90;L 3 19 21 19"),
    /// Stacked layers.
    LAYERS("Layers", Category.DESIGN, "layers|stack|levels|arrange", "L 12 3 21 8;L 21 8 12 13;L 12 13 3 8;L 3 8 12 3;L 3 12 12 17;L 12 17 21 12;L 3 16 12 21;L 12 21 21 16"),
    /// A leaf: nature or eco.
    LEAF("Leaf", Category.NATURE, "leaf|nature|eco|plant", "A 17.8 15.8 12 169.4 111.20001;A 8.2 6.2 12 -10.6 111.2;L 3.5 20.5 14 10"),
    /// A light bulb: an idea or tip.
    LIGHTBULB("Lightbulb", Category.SYMBOLS, "idea|tip|hint|light", "A 12 9 6 135 270;L 7.76 13.24 9 17;L 9 17 15 17;L 15 17 16.24 13.24;L 10 20.5 14 20.5"),
    /// Two chain links: a link.
    LINK("Link", Category.ACTIONS, "link|url|chain|hyperlink", "A 10.481 13.519 3.75 225 180;A 6.769 17.231 3.75 45 180;L 9.42 19.883 13.133 16.17;L 4.117 14.58 7.83 10.867;A 17.231 6.769 3.75 225 180;A 13.519 10.481 3.75 45 180;L 16.17 13.133 19.883 9.42;L 10.867 7.83 14.58 4.117"),
    /// A list.
    LIST("List", Category.TEXT, "items", "C 4.955 6.364 0.528;C 4.955 12 0.528;C 4.955 17.636 0.528;L 9.182 6.364 20.455 6.364;L 9.182 12 20.455 12;L 9.182 17.636 20.455 17.636"),
    /// Lines numbered 1 and 2: an ordered list.
    LIST_ORDERED("ListOrdered", Category.TEXT, "list|ordered|numbered", "L 5.25 3 5.25 9.75;L 3.563 4.688 5.25 3;A 5.25 15.938 1.688 180 225;L 6.443 17.131 3.563 21;L 3.563 21 7.313 21;L 10.5 6.375 21 6.375;L 10.5 17.625 21 17.625"),
    /// An indented list: tree view.
    LIST_TREE("ListTree", Category.LAYOUT, "tree|hierarchy|outline|indent", "L 4 6.667 20 6.667;L 6.667 6.667 6.667 17.333;L 6.667 12 10.667 12;L 6.667 17.333 10.667 17.333;L 12.667 12 20 12;L 12.667 17.333 20 17.333"),
    /// A ring with a gap: loading.
    LOADER("Loader", Category.STATUS, "loading|spinner|progress|busy", "A 12 12 9 -90 300"),
    /// A circle with four ticks: locate.
    LOCATE("Locate", Category.ACTIONS, "target|crosshair|focus|find", "C 12 12 8;L 12 4 12 8.364;L 12 20 12 15.636;L 4 12 8.364 12;L 20 12 15.636 12"),
    /// A closed lock.
    LOCK("Lock", Category.ACCOUNT, "locked|secure", "A 12 8.667 4.667 180 180;L 7.333 8.667 7.333 12;L 16.667 8.667 16.667 12;L 5.72 12 18.28 12;A 18.28 13.72 1.72 270 90;L 20 13.72 20 20.28;A 18.28 20.28 1.72 0 90;L 18.28 22 5.72 22;A 5.72 20.28 1.72 90 90;L 4 20.28 4 13.72;A 5.72 13.72 1.72 180 90"),
    /// A closed lock with a keyhole.
    LOCK_KEYHOLE("LockKeyhole", Category.ACCOUNT, "locked|secure|keyhole|private", "A 12 7.909 3.682 180 180;L 8.318 7.909 8.318 12.205;L 15.682 7.909 15.682 12.205;L 12 14.864 12 16.909;L 8.114 12.205 15.886 12.205;A 15.886 14.659 2.455 270 90;L 18.341 14.659 18.341 17.523;A 15.886 17.523 2.455 0 90;L 15.886 19.977 8.114 19.977;A 8.114 17.523 2.455 90 90;L 5.659 17.523 5.659 14.659;A 8.114 14.659 2.455 180 90"),
    /// An arrow entering a door: sign in.
    LOG_IN("LogIn", Category.ACTIONS, "login|signin|enter", "L 14 4 18 4;A 18 6 2 270 90;L 20 6 20 18;A 18 18 2 0 90;L 18 20 14 20;L 4 12 15 12;L 11 8 15 12;L 15 12 11 16"),
    /// An arrow leaving a door: sign out.
    LOG_OUT("LogOut", Category.ACTIONS, "logout|signout|exit|leave", "L 10 4 6 4;A 6 6 2 180 90;L 4 6 4 18;A 6 18 2 90 90;L 6 20 10 20;L 9 12 20 12;L 16 8 20 12;L 20 12 16 16"),
    /// An envelope: mail.
    MAIL("Mail", Category.COMMUNICATION, "envelope|email", "L 5 5 19 5;L 21 7 21 17;L 19 19 5 19;L 3 17 3 7;A 5 7 2 180 90;A 19 7 2 270 90;A 19 17 2 0 90;A 5 17 2 90 90;L 3.5 7 12 13;L 12 13 20.5 7"),
    /// A folded map.
    MAP("Map", Category.PLACES, "map|route|directions|atlas", "L 3 6 9 3.5;L 9 3.5 15 6;L 15 6 21 3.5;L 21 3.5 21 18;L 21 18 15 20.5;L 15 20.5 9 18;L 9 18 3 20.5;L 3 20.5 3 6;L 9 3.5 9 18;L 15 6 15 20.5"),
    /// A map pin: a location.
    MAP_PIN("MapPin", Category.PLACES, "location|place|marker|address", "A 12 9.5 7 144.31 251.38;L 17.69 13.58 12 21.5;L 6.31 13.58 12 21.5;C 12 9.5 2.5"),
    /// An M and a down arrow in a box: Markdown.
    MARKDOWN("Markdown", Category.TEXT, "markdown|document|text", "L 6 5.4 18 5.4;A 18 8.4 3 270 90;L 21 8.4 21 15.6;A 18 15.6 3 0 90;L 18 18.6 6 18.6;A 6 15.6 3 90 90;L 3 15.6 3 8.4;A 6 8.4 3 180 90;L 6.6 15 6.6 9;L 6.6 9 9.3 12.3;L 9.3 12.3 12 9;L 12 9 12 15;L 16.2 9 16.2 15;L 14.1 12.9 16.2 15;L 16.2 15 18.3 12.9"),
    /// Three horizontal lines: menu.
    MENU("Menu", Category.LAYOUT, "hamburger|lines", "L 4 6 20 6;L 4 12 20 12;L 4 18 20 18"),
    /// A round speech bubble: message.
    MESSAGE_CIRCLE("MessageCircle", Category.COMMUNICATION, "message|chat|comment|bubble", "A 12 11.5 8.5 150 330;L 4.64 15.75 3.5 20.5;L 3.5 20.5 7.75 18.86"),
    /// A square speech bubble: message.
    MESSAGE_SQUARE("MessageSquare", Category.COMMUNICATION, "message|chat|comment|feedback", "L 5 4 19 4;A 19 6 2 270 90;L 21 6 21 15;A 19 15 2 0 90;L 19 17 7.5 17;L 7.5 17 3 21;L 3 21 3 6;A 5 6 2 180 90"),
    /// A microphone: voice input.
    MIC("Mic", Category.MEDIA, "microphone|voice|record|audio", "L 12 3 12 3;L 15 6 15 11;L 12 14 12 14;L 9 11 9 6;A 12 6 3 180 90;A 12 6 3 270 90;A 12 11 3 0 90;A 12 11 3 90 90;A 12 11 6 0 180;L 12 17 12 21;L 9 21 15 21"),
    /// A struck-through microphone: muted input.
    MIC_OFF("MicOff", Category.MEDIA, "microphone|mute|voice|off", "L 12 3 12 3;L 15 6 15 11;L 12 14 12 14;L 9 11 9 6;A 12 6 3 180 90;A 12 6 3 270 90;A 12 11 3 0 90;A 12 11 3 90 90;A 12 11 6 0 180;L 12 17 12 21;L 9 21 15 21;L 4 4 20 20"),
    /// A minus sign.
    MINUS("Minus", Category.ACTIONS, "subtract|remove", "L 5 12 19 12"),
    /// A minus in a circle: remove.
    MINUS_CIRCLE("MinusCircle", Category.ACTIONS, "remove|subtract|delete|minus", "C 12 12 9;L 8 12 16 12"),
    /// Four squares in a grid: modules.
    MODULES("Modules", Category.LAYOUT, "modules|grid|blocks|extensions", "L 5.354 3.692 8.954 3.692;A 8.954 5.354 1.662 270 90;L 10.615 5.354 10.615 8.954;A 8.954 8.954 1.662 0 90;L 8.954 10.615 5.354 10.615;A 5.354 8.954 1.662 90 90;L 3.692 8.954 3.692 5.354;A 5.354 5.354 1.662 180 90;L 15.046 3.692 18.646 3.692;A 18.646 5.354 1.662 270 90;L 20.308 5.354 20.308 8.954;A 18.646 8.954 1.662 0 90;L 18.646 10.615 15.046 10.615;A 15.046 8.954 1.662 90 90;L 13.385 8.954 13.385 5.354;A 15.046 5.354 1.662 180 90;L 5.354 13.385 8.954 13.385;A 8.954 15.046 1.662 270 90;L 10.615 15.046 10.615 18.646;A 8.954 18.646 1.662 0 90;L 8.954 20.308 5.354 20.308;A 5.354 18.646 1.662 90 90;L 3.692 18.646 3.692 15.046;A 5.354 15.046 1.662 180 90;L 15.046 13.385 18.646 13.385;A 18.646 15.046 1.662 270 90;L 20.308 15.046 20.308 18.646;A 18.646 18.646 1.662 0 90;L 18.646 20.308 15.046 20.308;A 15.046 18.646 1.662 90 90;L 13.385 18.646 13.385 15.046;A 15.046 15.046 1.662 180 90"),
    /// A screen on a stand: desktop display.
    MONITOR("Monitor", Category.DEVICES, "monitor|display|screen|desktop", "L 5 4 19 4;L 21 6 21 14;L 19 16 5 16;L 3 14 3 6;A 5 6 2 180 90;A 19 6 2 270 90;A 19 14 2 0 90;A 5 14 2 90 90;L 12 16 12 20;L 8 20 16 20"),
    /// A moon: dark.
    MOON("Moon", Category.NATURE, "dark|night", "A 11.5 12.5 8.5 7.46 255.08;A 16.5 7.5 7 60.68 148.64001"),
    /// Three dots: more.
    MORE("More", Category.ACTIONS, "dots|ellipsis", "C 5 12 0.01;C 12 12 0.01;C 19 12 0.01"),
    /// A computer mouse: pointer device.
    MOUSE("Mouse", Category.DEVICES, "mouse|pointer|click|device", "L 12 3 12 3;L 18 9 18 15;L 12 21 12 21;L 6 15 6 9;A 12 9 6 180 90;A 12 9 6 270 90;A 12 15 6 0 90;A 12 15 6 90 90;L 12 7 12 10"),
    /// Arrows in four directions: move.
    MOVE("Move", Category.ARROWS, "move|drag|pan|position", "L 12 3 12 21;L 3 12 21 12;L 9 6 12 3;L 12 3 15 6;L 9 18 12 21;L 12 21 15 18;L 6 9 3 12;L 3 12 6 15;L 18 9 21 12;L 21 12 18 15"),
    /// Two beamed notes: music.
    MUSIC("Music", Category.MEDIA, "music|note|song|audio", "C 6.5 18 2.5;C 16.5 16 2.5;L 9 18 9 5;L 19 16 19 3;L 9 5 19 3"),
    /// A single eighth note: audio.
    MUSIC_NOTE("MusicNote", Category.MEDIA, "music|note|audio|sound", "L 13.929 17.143 13.929 3.643;L 13.929 3.643 19.714 6.214;C 9.686 17.786 1.783"),
    /// A navigation arrow: current direction.
    NAVIGATION("Navigation", Category.PLACES, "navigation|direction|gps|cursor", "L 4 11 20 4;L 20 4 13 20;L 13 20 11 13;L 11 13 4 11"),
    /// Lines with an arrow pointing left: outdent.
    OUTDENT("Outdent", Category.TEXT, "outdent|decrease|text|dedent", "L 4 5 20 5;L 11 10 20 10;L 11 14 20 14;L 4 19 20 19;L 7 9 4 12;L 4 12 7 15"),
    /// A taped box with an open lid: package.
    PACKAGE("Package", Category.DEVELOPMENT, "package|box|dependency|shipping", "L 4 8 6.5 4;L 6.5 4 17.5 4;L 17.5 4 20 8;L 6 8 18 8;L 20 10 20 18;L 18 20 6 20;L 4 18 4 10;A 6 10 2 180 90;A 18 10 2 270 90;A 18 18 2 0 90;A 6 18 2 90 90;L 12 4 12 8;L 10 8 10 12;L 10 12 14 12;L 14 12 14 8"),
    /// A painter's palette: colors or theme.
    PALETTE("Palette", Category.DESIGN, "colors|theme|paint|art", "A 12 12 9 70 310;A 19.2 19.2 4.31 163.04 123.92;C 7.5 12 0.25;C 9 8 0.25;C 13 6.5 0.25;C 16.5 9 0.25"),
    /// A window with a bottom panel.
    PANEL_BOTTOM("PanelBottom", Category.LAYOUT, "panel|bottom|layout|dock", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 3 14.483 21 14.483"),
    /// A window with a collapsed bottom panel.
    PANEL_BOTTOM_COLLAPSED("PanelBottomCollapsed", Category.LAYOUT, "panel|bottom|collapsed|hidden|layout", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 8.897 15.724 15.103 15.724"),
    /// A bottom panel with an arrow up: move to the editor.
    PANEL_BOTTOM_TO_EDITOR("PanelBottomToEditor", Category.LAYOUT, "panel|move|editor|up", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 3 14.483 21 14.483;L 11.69 14.483 11.69 7.655;L 8.586 10.759 11.69 7.655;L 11.69 7.655 14.793 10.759"),
    /// A window with a right panel.
    PANEL_RIGHT("PanelRight", Category.LAYOUT, "panel|right|layout|dock", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 14.793 4.552 14.793 19.448"),
    /// A window with a collapsed right panel.
    PANEL_RIGHT_COLLAPSED("PanelRightCollapsed", Category.LAYOUT, "panel|right|collapsed|hidden|layout", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 16.034 8.897 16.034 15.103"),
    /// A right panel with an arrow left: move to the editor.
    PANEL_RIGHT_TO_EDITOR("PanelRightToEditor", Category.LAYOUT, "panel|move|editor|left", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 14.793 4.552 14.793 19.448;L 14.793 11.69 6.724 11.69;L 9.828 8.586 6.724 11.69;L 6.724 11.69 9.828 14.793"),
    /// A paper clip: attachment.
    PAPERCLIP("Paperclip", Category.COMMUNICATION, "attachment|attach|clip|file", "L 13.77 8.11 8.46 13.41;A 9.88 14.83 2 45 180;L 11.29 16.24 18.01 9.53;A 15.54 7.05 3.5 225 180;L 13.06 4.58 5.28 12.35;A 8.46 15.54 4.5 45 180;L 11.65 18.72 17.3 13.06"),
    /// Pause.
    PAUSE("Pause", Category.MEDIA, "media", "L 9 5 9 19;L 15 5 15 19"),
    /// A pen nib: the vector pen tool.
    PEN_TOOL("PenTool", Category.DESIGN, "pen|vector|draw|bezier", "L 12 3 18 11.5;L 18 11.5 15.5 17;L 15.5 17 8.5 17;L 8.5 17 6 11.5;L 6 11.5 12 3;L 12 3 12 9.5;C 12 11.5 2;L 9.5 17 14.5 17;L 16 18.5 16 19.5;L 14.5 21 9.5 21;L 8 19.5 8 18.5;A 9.5 18.5 1.5 180 90;A 14.5 18.5 1.5 270 90;A 14.5 19.5 1.5 0 90;A 9.5 19.5 1.5 90 90"),
    /// A percent sign.
    PERCENT("Percent", Category.SYMBOLS, "percent|percentage|ratio|discount", "L 19 5 5 19;C 7 7 2.5;C 17 17 2.5"),
    /// A handset: call.
    PHONE("Phone", Category.COMMUNICATION, "phone|call|telephone|contact", "A 20 4 16.53 93.47 83.06;A 20 4 13.42 116.57 36.859993;L 3.5 5 4.5 3.5;L 4.5 3.5 8 3;L 8 3 10.5 7.5;L 10.5 7.5 8 10;L 19 20.5 20.5 19.5;L 20.5 19.5 21 16;L 21 16 16.5 13.5;L 16.5 13.5 14 16"),
    /// A pushpin: pin.
    PIN("Pin", Category.ACTIONS, "pin|attach|keep", "L 8 3 16 3;L 9.5 3 9.5 9;L 9.5 9 6 14;L 6 14 18 14;L 18 14 14.5 9;L 14.5 9 14.5 3;L 12 14 12 21"),
    /// A struck-out pushpin: unpin.
    PIN_OFF("PinOff", Category.ACTIONS, "pin|unpin|detach|remove", "L 3 3 21 21;L 8.5 3 16 3;L 14.5 3 14.5 9;L 14.5 9 17.5 13;L 8.5 10.5 6 14;L 6 14 12 14;L 12 14 12 21"),
    /// An eyedropper: pick a color.
    PIPETTE("Pipette", Category.DESIGN, "eyedropper|color|picker|sample", "L 4.5 19.5 4.5 17.38;L 4.5 17.38 12.63 9.25;L 4.5 19.5 6.62 19.5;L 6.62 19.5 14.75 11.37;L 10.86 7.48 16.52 13.14;L 12.28 8.89 16.17 5;L 15.11 11.72 19 7.83;A 17.58 6.42 2 225 180"),
    /// Play.
    PLAY("Play", Category.MEDIA, "media|start", "L 6.462 4.385 18.923 12;L 18.923 12 6.462 19.615;L 6.462 19.615 6.462 4.385"),
    /// A play triangle in a rounded square: video.
    PLAY_SQUARE("PlaySquare", Category.MEDIA, "play|video|movie|media", "L 5.488 4.286 18.512 4.286;A 18.512 6.774 2.488 270 90;L 21 6.774 21 17.226;A 18.512 17.226 2.488 0 90;L 18.512 19.714 5.488 19.714;A 5.488 17.226 2.488 90 90;L 3 17.226 3 6.774;A 5.488 6.774 2.488 180 90;L 9.429 8.143 9.429 15.857;L 9.429 8.143 16.5 12;L 16.5 12 9.429 15.857"),
    /// An electric plug: plugins or connections.
    PLUG("Plug", Category.DEVICES, "plug|plugin|extension|connect", "L 9 3 9 8;L 15 3 15 8;L 6 8 18 8;L 7 8 7 11;L 17 8 17 11;A 12 11 5 0 180;L 12 16 12 21"),
    /// A plus sign.
    PLUS("Plus", Category.ACTIONS, "add|new", "L 12 5 12 19;L 5 12 19 12"),
    /// A plus in a circle: add.
    PLUS_CIRCLE("PlusCircle", Category.ACTIONS, "add|new|create|plus", "C 12 12 9;L 12 8 12 16;L 8 12 16 12"),
    /// A power symbol: turn on or off.
    POWER("Power", Category.ACTIONS, "power|shutdown|on|off", "A 12 13 8 -60 300;L 12 3 12 12"),
    /// A printer: print.
    PRINTER("Printer", Category.ACTIONS, "print|printer|paper", "L 7 8 7 4;L 7 4 17 4;L 17 4 17 8;L 7 17 5 17;A 5 15 2 90 90;L 3 15 3 10;A 5 10 2 180 90;L 5 8 19 8;A 19 10 2 270 90;L 21 10 21 15;A 19 15 2 0 90;L 19 17 17 17;L 7 13 17 13;L 17 13 17 20;L 17 20 7 20;L 7 20 7 13"),
    /// A prompt without a box: a shell script.
    PROMPT("Prompt", Category.DEVELOPMENT, "prompt|shell|script|command", "L 3.643 6.214 9.429 12;L 9.429 12 3.643 17.786;L 13.286 17.786 20.357 17.786"),
    /// Lines beside a bar: a block quote.
    QUOTE("Quote", Category.TEXT, "quote|blockquote|citation", "L 3.75 3.75 3.75 20.25;L 9 6.75 21 6.75;L 9 12 21 12;L 9 17.25 17.25 17.25"),
    /// A receipt: a bill or invoice.
    RECEIPT("Receipt", Category.COMMERCE, "receipt|bill|invoice|order", "A 7 5 2 180 90;L 7 3 17 3;A 17 5 2 270 90;L 19 5 19 21;L 19 21 16.67 19.5;L 16.67 19.5 14.33 21;L 14.33 21 12 19.5;L 12 19.5 9.67 21;L 9.67 21 7.33 19.5;L 7.33 19.5 5 21;L 5 21 5 5;L 9 8 15 8;L 9 12 15 12;L 9 16 12.5 16"),
    /// Redo.
    REDO("Redo", Category.ARROWS, "repeat", "L 16 5 20 9;L 20 9 16 13;L 20 9 9 9;A 9 14 5 90 180;L 9 19 15 19"),
    /// Refresh.
    REFRESH("Refresh", Category.ARROWS, "reload|sync", "A 12 12 8 0 315;L 17.657 6.343 20 8.4;L 20 8.4 20 4.036;L 20 8.4 15.636 8.4"),
    /// A dot and an asterisk: a regular expression.
    REGEX("Regex", Category.DEVELOPMENT, "regex|regular|expression|pattern", "L 14.571 4.929 14.571 13.929;L 10.674 7.179 18.468 11.679;L 10.674 11.679 18.468 7.179;C 7.5 17.143 0.964"),
    /// Two arrows in a loop: repeat.
    REPEAT("Repeat", Category.ARROWS, "repeat|loop|cycle|again", "L 4 12 4 10;A 7 10 3 180 90;L 7 7 20 7;L 16.5 3.5 20 7;L 20 7 16.5 10.5;L 20 12 20 14;A 17 14 3 0 90;L 17 17 4 17;L 7.5 13.5 4 17;L 4 17 7.5 20.5"),
    /// An arrow bending down into a text box: replace.
    REPLACE("Replace", Category.ACTIONS, "replace|substitute|swap|text", "L 20.25 3 15 3;A 15 6 3 180 90;L 12 6 12 16.5;L 8.625 13.125 12 16.5;L 15.375 13.125 12 16.5;L 6 10.5 18 10.5;A 18 13.5 3 270 90;L 21 13.5 21 18;A 18 18 3 0 90;L 18 21 6 21;A 6 18 3 90 90;L 3 18 3 13.5;A 6 13.5 3 180 90"),
    /// An arrow bending down into stacked text boxes: replace all.
    REPLACE_ALL("ReplaceAll", Category.ACTIONS, "replace|all|substitute|bulk", "L 20.25 3 15 3;A 15 6 3 180 90;L 12 6 12 15;L 8.625 11.625 12 15;L 15.375 11.625 12 15;L 6 9 18 9;A 18 12 3 270 90;L 21 12 21 15;A 18 15 3 0 90;L 18 18 6 18;A 6 15 3 90 90;L 3 15 3 12;A 6 12 3 180 90;L 6 21.75 18 21.75"),
    /// A return arrow: enter.
    RETURN_KEY("ReturnKey", Category.ARROWS, "enter|return|key|newline", "L 19 5.7 19 14.8;L 19 14.8 5 14.8;L 5 14.8 8.5 11.3;L 5 14.8 8.5 18.3"),
    /// Two triangles pointing left: rewind.
    REWIND("Rewind", Category.MEDIA, "rewind|back|seek", "L 12 5.5 3 12;L 3 12 12 18.5;L 12 18.5 12 5.5;L 21 5.5 12 12;L 12 12 21 18.5;L 21 18.5 21 5.5"),
    /// A rocket: launch or deploy.
    ROCKET("Rocket", Category.DEVELOPMENT, "rocket|launch|deploy|release", "A 18.66 12.97 9 225 53.130005;A 11.03 5.34 9 351.87 53.130005;L 12.3 6.61 7.21 11.7;L 17.39 11.7 12.3 16.79;L 7.21 11.7 12.3 16.79;L 10.18 8.73 5.09 8.73;L 5.09 8.73 2.54 11.28;L 2.54 11.28 6.78 12.12;L 15.27 13.82 15.27 18.91;L 15.27 18.91 12.72 21.46;L 12.72 21.46 11.88 17.22;C 14.85 9.15 1.8;L 7.63 16.37 4.66 19.34"),
    /// An arrow turning back to the left: roll back.
    ROLLBACK("Rollback", Category.ARROWS, "rollback|revert|reset|back", "L 20 20 20 12;L 20 12 18.4 9.6;L 18.4 9.6 16 8.8;L 16 8.8 4 8.8;L 4 8.8 8.8 4;L 4 8.8 8.8 13.6"),
    /// A circular arrow turning counterclockwise: rotate left.
    ROTATE_CCW("RotateCcw", Category.ARROWS, "rotate|counterclockwise|turn|reset", "A 12 12 8 -135 295;L 4 3.5 4 8.5;L 4 8.5 9 8.5;L 6.34 6.34 4 8.5"),
    /// A dot with two waves: feed.
    RSS("Rss", Category.COMMUNICATION, "rss|feed|subscribe|news", "C 5.5 18.5 0.25;A 5 19 7.5 270 90;A 5 19 14 270 90"),
    /// A floppy disk: save.
    SAVE("Save", Category.ACTIONS, "save|disk|store|floppy", "L 6 4 16 4;L 16 4 20 8;L 20 8 20 18;A 18 18 2 0 90;L 18 20 6 20;A 6 18 2 90 90;L 4 18 4 6;A 6 6 2 180 90;L 8 4 8 8;L 8 8 14 8;L 7.5 20 7.5 14;L 7.5 14 16.5 14;L 16.5 14 16.5 20"),
    /// Scissors: cut.
    SCISSORS("Scissors", Category.ACTIONS, "cut|scissors|trim", "C 6 6 3;C 6 18 3;L 8.12 15.88 20 4;L 8.12 8.12 10.8 10.8;L 13.6 13.6 20 20"),
    /// A magnifier: search.
    SEARCH("Search", Category.ACTIONS, "magnifier|find", "C 10.652 10.652 6.402;L 15.853 15.853 19.75 19.75"),
    /// A paper plane: send.
    SEND("Send", Category.ACTIONS, "send|submit|message|plane", "L 21 3 3 10.5;L 3 10.5 10.5 13.5;L 10.5 13.5 13.5 21;L 13.5 21 21 3;L 10.5 13.5 21 3"),
    /// Two stacked units: server.
    SERVER("Server", Category.DEVICES, "server|host|remote|machine", "L 5.483 4.552 18.517 4.552;A 18.517 7.034 2.483 270 90;L 21 7.034 21 8.276;A 18.517 8.276 2.483 0 90;L 18.517 10.759 5.483 10.759;A 5.483 8.276 2.483 90 90;L 3 8.276 3 7.034;A 5.483 7.034 2.483 180 90;L 5.483 13.241 18.517 13.241;A 18.517 15.724 2.483 270 90;L 21 15.724 21 16.966;A 18.517 16.966 2.483 0 90;L 18.517 19.448 5.483 19.448;A 5.483 16.966 2.483 90 90;L 3 16.966 3 15.724;A 5.483 15.724 2.483 180 90;L 7.345 7.655 10.448 7.655;L 7.345 16.345 10.448 16.345"),
    /// Two sliders with knobs: settings.
    SETTINGS("Settings", Category.ACTIONS, "sliders|preferences|options|adjust", "L 3 7.846 6.462 7.846;C 9.231 7.846 2.769;L 12 7.846 21 7.846;L 3 16.154 12.692 16.154;C 15.462 16.154 2.769;L 18.231 16.154 21 16.154"),
    /// Three connected nodes: share.
    SHARE("Share", Category.ACTIONS, "share|network|connect|send", "C 18 5.5 2.5;C 6 12 2.5;C 18 18.5 2.5;L 8.2 10.81 15.8 6.69;L 8.2 13.19 15.8 17.31"),
    /// A shield: security.
    SHIELD("Shield", Category.ACCOUNT, "security|protection|safe|guard", "L 4.5 11.5 4.5 6;L 4.5 6 12 3;L 12 3 19.5 6;L 19.5 6 19.5 11.5;A 10.35 11.5 9.15 0 80.1;A 13.65 11.5 9.15 99.9 80.1"),
    /// A shield with a check mark: protected.
    SHIELD_CHECK("ShieldCheck", Category.ACCOUNT, "security|verified|protected|safe", "L 4.5 11.5 4.5 6;L 4.5 6 12 3;L 12 3 19.5 6;L 19.5 6 19.5 11.5;A 10.35 11.5 9.15 0 80.1;A 13.65 11.5 9.15 99.9 80.1;L 8.5 12 11 14.5;L 11 14.5 15.5 9.5"),
    /// A shopping bag.
    SHOPPING_BAG("ShoppingBag", Category.COMMERCE, "bag|shop|buy|store", "L 6 8 18 8;L 20 10 20 19;L 18 21 6 21;L 4 19 4 10;A 6 10 2 180 90;A 18 10 2 270 90;A 18 19 2 0 90;A 6 19 2 90 90;A 12 8 4 180 180"),
    /// A shopping cart.
    SHOPPING_CART("ShoppingCart", Category.COMMERCE, "cart|shop|buy|checkout", "L 2.5 3.5 5 3.5;L 5 3.5 7.5 15;L 7.5 15 18 15;L 18 15 20.5 7;L 20.5 7 6 7;C 9 19.5 1.5;C 17 19.5 1.5"),
    /// Arrows from opposite corners: shrink.
    SHRINK("Shrink", Category.ARROWS, "fullscreen|exit|minimize|reduce", "L 19.5 4.5 14.25 9.75;L 18.75 9.75 14.25 9.75;L 14.25 9.75 14.25 5.25;L 4.5 19.5 9.75 14.25;L 5.25 14.25 9.75 14.25;L 9.75 14.25 9.75 18.75"),
    /// Two crossing arrows: shuffle.
    SHUFFLE("Shuffle", Category.ARROWS, "shuffle|random|mix", "L 4 7 7 7;L 7 7 15 17;L 15 17 20 17;L 17 14 20 17;L 20 17 17 20;L 4 17 7 17;L 7 17 15 7;L 15 7 20 7;L 17 4 20 7;L 20 7 17 10"),
    /// A window with a left sidebar.
    SIDEBAR("Sidebar", Category.LAYOUT, "sidebar|panel|layout|left", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 9.207 4.552 9.207 19.448"),
    /// A window with a collapsed left sidebar.
    SIDEBAR_COLLAPSED("SidebarCollapsed", Category.LAYOUT, "sidebar|collapsed|hidden|layout", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 7.966 8.897 7.966 15.103"),
    /// A sigma: a math formula.
    SIGMA("Sigma", Category.TEXT, "math|formula|sum|equation", "L 19.5 3.75 5.25 3.75;L 5.25 3.75 13.5 12;L 13.5 12 5.25 20.25;L 5.25 20.25 19.5 20.25"),
    /// A window split into top and bottom.
    SINGLE_COLUMN("SingleColumn", Category.LAYOUT, "rows|unified|diff|layout", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 3 11.69 21 11.69"),
    /// A triangle against a bar: previous track.
    SKIP_BACK("SkipBack", Category.MEDIA, "previous|skip|back|track", "L 5 5 5 19;L 19 5 9 12;L 9 12 19 19;L 19 19 19 5"),
    /// A triangle against a bar: next track.
    SKIP_FORWARD("SkipForward", Category.MEDIA, "next|skip|forward|track", "L 5 5 15 12;L 15 12 5 19;L 5 19 5 5;L 19 5 19 19"),
    /// A phone screen: mobile.
    SMARTPHONE("Smartphone", Category.DEVICES, "smartphone|mobile|phone|device", "L 8.5 3 15.5 3;L 17.5 5 17.5 19;L 15.5 21 8.5 21;L 6.5 19 6.5 5;A 8.5 5 2 180 90;A 15.5 5 2 270 90;A 15.5 19 2 0 90;A 8.5 19 2 90 90;L 11 17.5 13 17.5"),
    /// A smiling face: happy or feedback.
    SMILE("Smile", Category.SYMBOLS, "smile|happy|emoji|feedback", "C 12 12 9;A 12 11 5 37 106;C 9 9.5 0.25;C 15 9.5 0.25"),
    /// A snowflake: cold or frozen.
    SNOWFLAKE("Snowflake", Category.NATURE, "snow|cold|winter|freeze", "L 12 21 12 3;L 4.21 16.5 19.79 7.5;L 4.21 7.5 19.79 16.5;L 9.88 4.38 12 6.5;L 12 6.5 14.12 4.38;L 17.54 6.35 16.76 9.25;L 16.76 9.25 19.66 10.03;L 19.66 13.97 16.76 14.75;L 16.76 14.75 17.54 17.65;L 14.12 19.62 12 17.5;L 12 17.5 9.88 19.62;L 6.46 17.65 7.24 14.75;L 7.24 14.75 4.34 13.97;L 4.34 10.03 7.24 9.25;L 7.24 9.25 6.46 6.35"),
    /// Up and down arrows: sort.
    SORT("Sort", Category.ARROWS, "order", "L 8 4 8 20;L 4 8 8 4;L 8 4 12 8;L 16 20 16 4;L 12 16 16 20;L 16 20 20 16"),
    /// Two four-pointed stars: generate.
    SPARKLE("Sparkle", Category.NATURE, "sparkle|magic|ai|generate", "A 18.231 5.769 7.615 90 90;A 3 5.769 7.615 0 90;A 3 21 7.615 270 90;A 18.231 21 7.615 180 90;A 21 3 3.462 90 90;A 14.077 3 3.462 0 90;A 14.077 9.923 3.462 270 90;A 21 9.923 3.462 180 90"),
    /// A window split into two halves.
    SPLIT_VIEW("SplitView", Category.LAYOUT, "split|columns|preview|layout", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 11.69 4.552 11.69 19.448"),
    /// A check mark in a rounded square: a task.
    SQUARE_CHECK("SquareCheck", Category.TEXT, "task|todo|checkbox|done", "L 7.5 3 16.5 3;A 16.5 7.5 4.5 270 90;L 21 7.5 21 16.5;A 16.5 16.5 4.5 0 90;L 16.5 21 7.5 21;A 7.5 16.5 4.5 90 90;L 3 16.5 3 7.5;A 7.5 7.5 4.5 180 90;L 7.5 12.375 10.5 15.375;L 10.5 15.375 16.5 9"),
    /// A star.
    STAR("Star", Category.SYMBOLS, "favorite|rating", "L 12 3.3 14.35 9.56;L 14.35 9.56 21.04 9.86;L 21.04 9.86 15.8 14.04;L 15.8 14.04 17.58 20.49;L 17.58 20.49 12 16.8;L 12 16.8 6.42 20.49;L 6.42 20.49 8.2 14.04;L 8.2 14.04 2.96 9.86;L 2.96 9.86 9.65 9.56;L 9.65 9.56 12 3.3"),
    /// A square: stop.
    STOP("Stop", Category.MEDIA, "stop|media|halt|square", "L 5.077 5.077 18.923 5.077;L 18.923 5.077 18.923 18.923;L 18.923 18.923 5.077 18.923;L 5.077 18.923 5.077 5.077"),
    /// A letter S struck through.
    STRIKETHROUGH("Strikethrough", Category.TEXT, "strikethrough|strike|delete|text", "A 12 7.875 4.125 90 234;A 12 16.125 4.125 270 234;L 3 12 21 12"),
    /// A check mark in a circle: success.
    SUCCESS("Success", Category.STATUS, "check|circle|done", "C 12 12 9;L 7.909 12.409 10.773 15.273;L 10.773 15.273 16.091 9.136"),
    /// A sun: light.
    SUN("Sun", Category.NATURE, "light|day", "C 12 12 4;L 19 12 21 12;L 16.949747 16.949747 18.36396 18.36396;L 12 19 12 21;L 7.0502524 16.949747 5.6360393 18.36396;L 5 12 3 12;L 7.0502524 7.0502524 5.6360393 5.6360393;L 12 5 12 3;L 16.949747 7.0502524 18.36396 5.6360393"),
    /// A circle with a dot: variable.
    SYMBOL_FIELD("SymbolField", Category.DEVELOPMENT, "field|variable|constant|property", "C 12 12 7.609;C 12 12 0.941"),
    /// A short arrow pointing up and right: a symbolic link.
    SYMLINK("Symlink", Category.FILES, "symlink|link|shortcut|alias", "L 5 19 19 5;L 19 5 9.375 5;L 19 5 19 14.625"),
    /// Two arrows chasing around a circle: sync.
    SYNC("Sync", Category.ARROWS, "sync|exchange|remote", "A 12 12 8 180 135;L 17.657 6.343 20 8.444;L 20 8.444 20 4;L 20 8.444 15.556 8.444;A 12 12 8 0 135;L 6.343 17.657 4 15.556;L 4 15.556 4 20;L 4 15.556 8.444 15.556"),
    /// A box with a header row, two rows and a column: a table or spreadsheet.
    TABLE("Table", Category.TEXT, "table|grid|cells|spreadsheet|csv", "L 3.643 4.286 20.357 4.286;L 20.357 4.286 20.357 19.714;L 20.357 19.714 3.643 19.714;L 3.643 19.714 3.643 4.286;L 3.643 10.071 20.357 10.071;L 3.643 15.214 20.357 15.214;L 10.714 4.286 10.714 19.714"),
    /// Lines with alternate ones indented: a table of contents.
    TABLE_OF_CONTENTS("TableOfContents", Category.TEXT, "contents|toc|outline|index", "L 3 5.25 21 5.25;L 8.25 9.75 21 9.75;L 3 14.25 21 14.25;L 8.25 18.75 21 18.75"),
    /// A tablet screen: tablet.
    TABLET("Tablet", Category.DEVICES, "tablet|ipad|device|screen", "L 6.5 3 17.5 3;L 19.5 5 19.5 19;L 17.5 21 6.5 21;L 4.5 19 4.5 5;A 6.5 5 2 180 90;A 17.5 5 2 270 90;A 17.5 19 2 0 90;A 6.5 19 2 90 90;L 11 17.5 13 17.5"),
    /// A tag: label.
    TAG("Tag", Category.DEVELOPMENT, "tag|label|release", "L 3 12 9 5.25;L 9 5.25 18 5.25;A 18 7.5 2.25 270 90;L 20.25 7.5 20.25 16.5;A 18 16.5 2.25 0 90;L 18 18.75 9 18.75;L 9 18.75 3 12;C 9.75 12 1.35"),
    /// A prompt in a box: terminal.
    TERMINAL("Terminal", Category.DEVICES, "terminal|console|shell|prompt", "L 6.724 4.552 17.276 4.552;A 17.276 8.276 3.724 270 90;L 21 8.276 21 15.724;A 17.276 15.724 3.724 0 90;L 17.276 19.448 6.724 19.448;A 6.724 15.724 3.724 90 90;L 3 15.724 3 8.276;A 6.724 8.276 3.724 180 90;L 7.345 8.897 10.448 12;L 10.448 12 7.345 15.103;L 12.31 15.103 16.655 15.103"),
    /// Three lines, the last short: text.
    TEXT("Text", Category.TEXT, "text|paragraph|heading|lines", "L 3.757 5.659 20.243 5.659;L 3.757 12 20.243 12;L 3.757 18.341 14.536 18.341"),
    /// A thumb pointing down: dislike or reject.
    THUMBS_DOWN("ThumbsDown", Category.SYMBOLS, "dislike|reject|bad|no", "L 4.5 3 5.5 3;L 7 4.5 7 12;L 5.5 13.5 4.5 13.5;L 3 12 3 4.5;A 4.5 4.5 1.5 180 90;A 5.5 4.5 1.5 270 90;A 5.5 12 1.5 0 90;A 4.5 12 1.5 90 90;L 7 13 10.5 20.5;A 11.5 18.5 2.2 -15 132;L 13.63 17.93 13 14;L 13 14 19 14;A 19 12 2 -15 105;L 20.93 11.48 19.5 4.5;A 17.5 5 1.5 -90 90;L 17.5 3.5 7 3.5"),
    /// A thumb pointing up: like or approve.
    THUMBS_UP("ThumbsUp", Category.SYMBOLS, "like|approve|good|yes", "L 4.5 10.5 5.5 10.5;L 7 12 7 19.5;L 5.5 21 4.5 21;L 3 19.5 3 12;A 4.5 12 1.5 180 90;A 5.5 12 1.5 270 90;A 5.5 19.5 1.5 0 90;A 4.5 19.5 1.5 90 90;L 7 11 10.5 3.5;A 11.5 5.5 2.2 243 132;L 13.63 6.07 13 10;L 13 10 19 10;A 19 12 2 270 105;L 20.93 12.52 19.5 19.5;A 17.5 19 1.5 0 90;L 17.5 20.5 7 20.5"),
    /// A stopwatch: a timer.
    TIMER("Timer", Category.TIME, "timer|stopwatch|countdown|duration", "C 12 13.5 7.5;L 10 3 14 3;L 12 3 12 6;L 12 13.5 14.5 11;L 18.1 7.4 19.5 6"),
    /// A trash can: delete.
    TRASH("Trash", Category.ACTIONS, "delete|remove|bin", "L 4 6 20 6;L 9 6 9 4;L 9 4 15 4;L 15 4 15 6;L 6 6 6 19;A 8 19 2 90 90;L 8 21 16 21;A 16 19 2 0 90;L 18 19 18 6;L 10 10.5 10 16.5;L 14 10.5 14 16.5"),
    /// A triangle.
    TRIANGLE("Triangle", Category.SYMBOLS, "triangle|shape", "L 12 3.5 21 19.5;L 21 19.5 3 19.5;L 3 19.5 12 3.5"),
    /// A delivery truck: shipping.
    TRUCK("Truck", Category.COMMERCE, "truck|delivery|shipping|transport", "L 4.5 5 14 5;A 4.5 7 2 180 90;L 2.5 7 2.5 18;L 2.5 18 5 18;L 9 18 15 18;L 14 5 14 18;L 14 9 18 9;L 18 9 21.5 13;L 21.5 13 21.5 18;L 21.5 18 19 18;C 7 18 2;C 17 18 2"),
    /// A letter T: text type.
    TYPE("Type", Category.TEXT, "type|font|text|typography", "L 5 7 5 4.5;L 5 4.5 19 4.5;L 19 4.5 19 7;L 12 4.5 12 19.5;L 9 19.5 15 19.5"),
    /// An umbrella: rain protection.
    UMBRELLA("Umbrella", Category.NATURE, "umbrella|rain|protection|insurance", "A 12 12 9 180 180;A 6 12 3 180 180;A 12 12 3 180 180;A 18 12 3 180 180;L 12 12 12 18.5;A 10 18.5 2 0 180"),
    /// An underlined U: underline.
    UNDERLINE("Underline", Category.TEXT, "underline|text|format", "L 7 4 7 11;A 12 11 5 0 180;L 17 11 17 4;L 5 20 19 20"),
    /// Undo.
    UNDO("Undo", Category.ARROWS, "revert", "L 8 5 4 9;L 4 9 8 13;L 4 9 15 9;A 15 14 5 -90 180;L 15 19 9 19"),
    /// A broken chain link: unlink.
    UNLINK("Unlink", Category.ACTIONS, "unlink|broken|disconnect|detach", "A 9 15 3 -135 180;A 6 18 3 45 180;L 8.121 20.121 11.121 17.121;L 3.879 15.879 6.879 12.879;A 18 6 3 -135 180;A 15 9 3 45 180;L 17.121 11.121 20.121 8.121;L 12.879 6.879 15.879 3.879;L 9 3 9 5.5;L 3 9 5.5 9;L 15 21 15 18.5;L 21 15 18.5 15"),
    /// An open lock.
    UNLOCK("Unlock", Category.ACCOUNT, "unlocked|open", "A 12 7.909 3.682 180 180;L 8.318 7.909 8.318 12;L 15.682 7.909 15.682 8.727;L 12 14.864 12 16.909;L 7.909 12 16.091 12;A 16.091 14.455 2.455 270 90;L 18.545 14.455 18.545 17.727;A 16.091 17.727 2.455 0 90;L 16.091 20.182 7.909 20.182;A 7.909 17.727 2.455 90 90;L 5.455 17.727 5.455 14.455;A 7.909 14.455 2.455 180 90"),
    /// Upload.
    UPLOAD("Upload", Category.ACTIONS, "send", "L 12 16 12 5;L 7 10 12 5;L 12 5 17 10;L 4 15 4 18;A 6 18 2 90 90;L 6 20 18 20;A 18 18 2 0 90;L 20 18 20 15"),
    /// An arrow rising from a line: upload.
    UPLOAD_LINE("UploadLine", Category.ACTIONS, "upload|send|publish|push", "L 12 4 12 15.636;L 12 4 7.636 8.364;L 12 4 16.364 8.364;L 4.727 20 19.273 20"),
    /// A USB plug: connector.
    USB("Usb", Category.DEVICES, "usb|plug|connector|port", "L 8 10 8 3;L 8 3 16 3;L 16 3 16 10;C 10.5 6.5 0.25;C 13.5 6.5 0.25;L 8 10 16 10;L 18 12 18 16;L 16 18 8 18;L 6 16 6 12;A 8 12 2 180 90;A 16 12 2 270 90;A 16 16 2 0 90;A 8 16 2 90 90;L 12 18 12 21.5"),
    /// A person: user.
    USER("User", Category.ACCOUNT, "person|account|profile", "C 12 8 4;A 12 21 7.5 180 180"),
    /// A person with a check mark: a verified user.
    USER_CHECK("UserCheck", Category.ACCOUNT, "user|verified|approved|friend", "C 9 8 3.5;A 9 20.5 6.5 180 180;L 15.5 10 17.5 12;L 17.5 12 21.5 8"),
    /// A person with a minus: remove a user.
    USER_MINUS("UserMinus", Category.ACCOUNT, "user|remove|delete", "C 9 8 3.5;A 9 20.5 6.5 180 180;L 16 10 22 10"),
    /// A person with a plus: add a user.
    USER_PLUS("UserPlus", Category.ACCOUNT, "user|add|invite|new", "C 9 8 3.5;A 9 20.5 6.5 180 180;L 19 7 19 13;L 16 10 22 10"),
    /// Two people: a group.
    USERS("Users", Category.ACCOUNT, "people|group|team|members", "C 9 8.5 3.5;A 9 21 6.5 180 180;A 16 7.5 3 -75 170;A 16 21 5.5 285 75"),
    /// A video camera: video.
    VIDEO("Video", Category.MEDIA, "video|camera|record|movie", "L 5 6 14 6;L 16 8 16 16;L 14 18 5 18;L 3 16 3 8;A 5 8 2 180 90;A 14 8 2 270 90;A 14 16 2 0 90;A 5 16 2 90 90;L 16 10 21 7;L 21 7 21 17;L 21 17 16 14"),
    /// A speaker with one wave: volume.
    VOLUME("Volume", Category.MEDIA, "volume|speaker|sound|audio", "L 4 9 8 9;L 8 9 13 4.5;L 13 4.5 13 19.5;L 13 19.5 8 15;L 8 15 4 15;L 4 15 4 9;A 13 12 4 -50 100"),
    /// A speaker with two waves: loud volume.
    VOLUME_HIGH("VolumeHigh", Category.MEDIA, "volume|speaker|loud|sound", "L 4 9 8 9;L 8 9 13 4.5;L 13 4.5 13 19.5;L 13 19.5 8 15;L 8 15 4 15;L 4 15 4 9;A 13 12 4 -50 100;A 13 12 8 -50 100"),
    /// A speaker with a cross: muted sound.
    VOLUME_OFF("VolumeOff", Category.MEDIA, "volume|mute|speaker|silent", "L 4 9 8 9;L 8 9 13 4.5;L 13 4.5 13 19.5;L 13 19.5 8 15;L 8 15 4 15;L 4 15 4 9;L 16 9.5 21 14.5;L 21 9.5 16 14.5"),
    /// A wallet: balance or funds.
    WALLET("Wallet", Category.COMMERCE, "wallet|money|balance|funds", "L 5 5 19 5;L 21 7 21 18;L 19 20 5 20;L 3 18 3 7;A 5 7 2 180 90;A 19 7 2 270 90;A 19 18 2 0 90;A 5 18 2 90 90;L 21 9.5 16 9.5;A 16 12 2.5 90 180;L 16 14.5 21 14.5;C 16.3 12 0.25"),
    /// An exclamation mark in a triangle: warning.
    WARNING("Warning", Category.STATUS, "caution|exclamation", "L 12 3.818 21 19.364;L 21 19.364 3 19.364;L 3 19.364 12 3.818;L 12 9.545 12 13.636;C 12 16.909 0.205"),
    /// Letters on a bracket: match whole words.
    WHOLE_WORD("WholeWord", Category.TEXT, "word|whole|match|search", "C 8.5 11.5 2.5;L 11 9 11 14;L 13 5 13 14;C 15.5 11.5 2.5;L 4 16 4 19;L 4 19 20 19;L 20 19 20 16"),
    /// A dot with three waves: wireless network.
    WIFI("Wifi", Category.DEVICES, "wifi|wireless|network|signal", "C 12 19 0.25;A 12 19 4.5 225 90;A 12 19 9 225 90;A 12 19 13.5 225 90"),
    /// Struck-through waves: no network.
    WIFI_OFF("WifiOff", Category.DEVICES, "wifi|offline|disconnected|network", "C 12 19 0.25;A 12 19 4.5 225 90;A 12 19 9 225 90;A 12 19 13.5 225 90;L 4 4 20 20"),
    /// A square: maximize the window.
    WINDOW_MAXIMIZE("WindowMaximize", Category.LAYOUT, "window|maximize|square|fullscreen", "L 4 4 20 4;L 20 4 20 20;L 20 20 4 20;L 4 20 4 4"),
    /// Two overlapping squares: restore the window.
    WINDOW_RESTORE("WindowRestore", Category.LAYOUT, "window|restore|unmaximize", "L 4 7.2 16.8 7.2;L 16.8 7.2 16.8 20;L 16.8 20 4 20;L 4 20 4 7.2;L 7.2 7.2 7.2 4;L 7.2 4 20 4;L 20 4 20 16.8;L 20 16.8 16.8 16.8"),
    /// Two boxes joined by a bent line: a worktree checked out from the same repository.
    WORKTREE("Worktree", Category.DEVELOPMENT, "worktree|git|checkout|branch", "L 6.188 3.938 9.188 3.938;A 9.188 6.188 2.25 270 90;L 11.438 6.188 11.438 9.188;A 9.188 9.188 2.25 0 90;L 9.188 11.438 6.188 11.438;A 6.188 9.188 2.25 90 90;L 3.938 9.188 3.938 6.188;A 6.188 6.188 2.25 180 90;L 14.813 12.563 17.813 12.563;A 17.813 14.813 2.25 270 90;L 20.063 14.813 20.063 17.813;A 17.813 17.813 2.25 0 90;L 17.813 20.063 14.813 20.063;A 14.813 17.813 2.25 90 90;L 12.563 17.813 12.563 14.813;A 14.813 14.813 2.25 180 90;L 7.688 11.438 7.688 14.063;A 9.938 14.063 2.25 90 90;L 9.938 16.313 12.563 16.313"),
    /// A wrench: tools or maintenance.
    WRENCH("Wrench", Category.DEVELOPMENT, "wrench|tool|fix|maintenance", "A 16 8 5 345 126.399994;A 16 8 5 158.6 126.399994;L 14.18 12.66 7.41 19.41;L 11.34 9.82 4.59 16.59;A 6 18 2 45 180;L 20.83 6.71 18.71 8.83;L 18.71 8.83 15.17 5.29;L 15.17 5.29 17.29 3.17"),
    /// A lightning bolt: power or speed.
    ZAP("Zap", Category.NATURE, "lightning|power|fast|energy", "L 13 2.5 4.5 13.5;L 4.5 13.5 11.5 13.5;L 11.5 13.5 10.5 21.5;L 10.5 21.5 19.5 10.5;L 19.5 10.5 12.5 10.5;L 12.5 10.5 13 2.5"),
    /// A box with a zipper: a compressed archive.
    ZIPPER("Zipper", Category.FILES, "zipper|archive|zip|compressed", "L 5.488 3 18.512 3;A 18.512 5.488 2.488 270 90;L 21 5.488 21 18.512;A 18.512 18.512 2.488 0 90;L 18.512 21 5.488 21;A 5.488 18.512 2.488 90 90;L 3 18.512 3 5.488;A 5.488 5.488 2.488 180 90;L 10.457 3 12 3;L 10.457 6.214 13.543 6.214;L 10.457 9.429 13.543 9.429;L 10.465 14.323 13.535 14.323;L 10.465 15.56 13.535 15.56;L 10.465 16.797 13.535 16.797;L 10.465 18.035 13.535 18.035"),
    /// A magnifier with a plus: zoom in.
    ZOOM_IN("ZoomIn", Category.ACTIONS, "zoom|magnify|enlarge|bigger", "C 11 11 6.5;L 16 16 20 20;L 11 8 11 14;L 8 11 14 11"),
    /// A magnifier with a minus: zoom out.
    ZOOM_OUT("ZoomOut", Category.ACTIONS, "zoom|magnify|reduce|smaller", "C 11 11 6.5;L 16 16 20 20;L 8 11 14 11"),
    ;

    /// Groups of related icons in the catalog.
    public enum Category {
        /// Arrows.
        ARROWS("Arrows"),
        /// Actions.
        ACTIONS("Actions"),
        /// Status.
        STATUS("Status"),
        /// Files and folders.
        FILES("Files and folders"),
        /// Text and formatting.
        TEXT("Text and formatting"),
        /// Layout.
        LAYOUT("Layout"),
        /// Media.
        MEDIA("Media"),
        /// Communication.
        COMMUNICATION("Communication"),
        /// Devices.
        DEVICES("Devices"),
        /// Development.
        DEVELOPMENT("Development"),
        /// Account and security.
        ACCOUNT("Account and security"),
        /// Places.
        PLACES("Places"),
        /// Commerce.
        COMMERCE("Commerce"),
        /// Time.
        TIME("Time"),
        /// Weather and nature.
        NATURE("Weather and nature"),
        /// Design.
        DESIGN("Design"),
        /// Shapes and symbols.
        SYMBOLS("Shapes and symbols"),
        ;

        private final String label;

        Category(String label) { this.label = label; }

        /// {@return the English display name}
        public String label() { return this.label; }
    }

    private final String label, geometry;
    private final Category category;
    private final List<String> keywords;
    private volatile List<Stroke> strokes;

    Icons(String label, Category category, String keywords, String geometry) {
        this.label = label;
        this.category = category;
        this.keywords = List.of(keywords.split("\\|"));
        this.geometry = geometry;
    }

    /// {@return the original CPUI icon name}
    public String label() { return this.label; }

    /// {@return the icon's category}
    public Category category() { return this.category; }

    /// {@return English search keywords}
    public List<String> keywords() { return this.keywords; }

    @Override
    public List<Stroke> strokes() {
        var decoded = this.strokes;
        if (decoded != null) return decoded;
        var strokes = new ArrayList<Stroke>();
        for (var encoded : this.geometry.split(";")) {
            var parts = encoded.split(" ");
            var values = new float[parts.length - 1];
            for (var i = 0; i < values.length; i++) values[i] = Float.parseFloat(parts[i + 1]);
            strokes.add(switch (parts[0]) {
                case "L" -> new Line(values[0], values[1], values[2], values[3]);
                case "C" -> new Circle(values[0], values[1], values[2]);
                case "A" -> new Arc(values[0], values[1], values[2], values[3], values[4]);
                default -> throw new IllegalStateException("Unknown stroke: " + parts[0]);
            });
        }
        decoded = List.copyOf(strokes);
        this.strokes = decoded;
        return decoded;
    }
}
