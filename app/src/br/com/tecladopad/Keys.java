package br.com.tecladopad;

import android.view.KeyEvent;
import java.util.List;

/** Nomes das teclas em português. */
final class Keys {
    static String name(int in) {
        switch (in) {
            case Mapping.MOUSE_LEFT: return "Mouse esq.";
            case Mapping.MOUSE_RIGHT: return "Mouse dir.";
            case Mapping.MOUSE_MIDDLE: return "Mouse meio";
            case Mapping.MOUSE_BACK: return "Mouse 4";
            case Mapping.MOUSE_FORWARD: return "Mouse 5";
            case Mapping.WHEEL_UP: return "Roda ↑";
            case Mapping.WHEEL_DOWN: return "Roda ↓";
            case KeyEvent.KEYCODE_CTRL_LEFT: return "Ctrl";
            case KeyEvent.KEYCODE_CTRL_RIGHT: return "Ctrl dir.";
            case KeyEvent.KEYCODE_SHIFT_LEFT: return "Shift";
            case KeyEvent.KEYCODE_SHIFT_RIGHT: return "Shift dir.";
            case KeyEvent.KEYCODE_ALT_LEFT: return "Alt";
            case KeyEvent.KEYCODE_ALT_RIGHT: return "AltGr";
            case KeyEvent.KEYCODE_SPACE: return "Espaço";
            case KeyEvent.KEYCODE_ENTER: return "Enter";
            case KeyEvent.KEYCODE_ESCAPE: return "Esc";
            case KeyEvent.KEYCODE_TAB: return "Tab";
            case KeyEvent.KEYCODE_DEL: return "Apagar";
            case KeyEvent.KEYCODE_FORWARD_DEL: return "Delete";
            case KeyEvent.KEYCODE_CAPS_LOCK: return "Caps";
            case KeyEvent.KEYCODE_MOVE_HOME: return "Home";
            case KeyEvent.KEYCODE_MOVE_END: return "End";
            case KeyEvent.KEYCODE_INSERT: return "Insert";
            case KeyEvent.KEYCODE_PAGE_UP: return "PgUp";
            case KeyEvent.KEYCODE_PAGE_DOWN: return "PgDn";
            case KeyEvent.KEYCODE_DPAD_UP: return "↑";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "↓";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "←";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "→";
            case KeyEvent.KEYCODE_COMMA: return ",";
            case KeyEvent.KEYCODE_PERIOD: return ".";
            case KeyEvent.KEYCODE_MINUS: return "-";
            case KeyEvent.KEYCODE_EQUALS: return "=";
            case KeyEvent.KEYCODE_SLASH: return "/";
            case KeyEvent.KEYCODE_SEMICOLON: return ";";
            case KeyEvent.KEYCODE_GRAVE: return "'";
            default:
        }
        if (in >= KeyEvent.KEYCODE_NUMPAD_0 && in <= KeyEvent.KEYCODE_NUMPAD_9) return "Num " + (in - KeyEvent.KEYCODE_NUMPAD_0);
        String s = KeyEvent.keyCodeToString(in).replace("KEYCODE_", "").replace('_', ' ');
        return s.matches("\\d+") && s.length() > 2 ? "Tecla " + s : s;
    }

    static String join(List<Integer> l, String none) {
        if (l.isEmpty()) return none;
        StringBuilder b = new StringBuilder();
        for (int k : l) b.append(b.length() > 0 ? " ou " : "").append(name(k));
        return b.toString();
    }

    static String brief(List<Integer> l) {
        if (l.isEmpty()) return "—";
        return l.size() == 1 ? name(l.get(0)) : name(l.get(l.size() - 1)) + " +" + (l.size() - 1);
    }
}
