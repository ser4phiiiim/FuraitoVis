package dev.furaito;

/** One option of a module: a name and a list of values to cycle through. */
public class Setting {
    public final String title;
    public final String[] values;
    public int index;

    Setting(String title, int index, String... values) {
        this.title = title;
        this.index = index;
        this.values = values;
    }

    public String value() {
        return values[index];
    }

    public void step(int direction) {
        index = Math.floorMod(index + direction, values.length);
    }
}
