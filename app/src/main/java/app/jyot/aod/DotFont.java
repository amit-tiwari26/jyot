package app.jyot.aod;

/** A 5 x 7 dot-matrix alphabet, one row per string of bits. */
final class DotFont {
    private static final String KEYS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ%-";
    private static final int[][] ROWS = {
            {14, 17, 19, 21, 25, 17, 14}, {4, 12, 4, 4, 4, 4, 14}, {14, 17, 1, 2, 4, 8, 31}, {31, 2, 4, 2, 1, 17, 14}, {2, 6, 10, 18, 31, 2, 2},
            {31, 16, 30, 1, 1, 17, 14}, {6, 8, 16, 30, 17, 17, 14}, {31, 1, 2, 4, 8, 8, 8}, {14, 17, 17, 14, 17, 17, 14}, {14, 17, 17, 15, 1, 2, 12},
            {14, 17, 17, 31, 17, 17, 17}, {30, 17, 17, 30, 17, 17, 30}, {14, 17, 16, 16, 16, 17, 14}, {28, 18, 17, 17, 17, 18, 28},
            {31, 16, 16, 30, 16, 16, 31}, {31, 16, 16, 30, 16, 16, 16}, {14, 17, 16, 23, 17, 17, 15}, {17, 17, 17, 31, 17, 17, 17},
            {14, 4, 4, 4, 4, 4, 14}, {7, 2, 2, 2, 2, 18, 12}, {17, 18, 20, 24, 20, 18, 17}, {16, 16, 16, 16, 16, 16, 31},
            {17, 27, 21, 21, 17, 17, 17}, {17, 17, 25, 21, 19, 17, 17}, {14, 17, 17, 17, 17, 17, 14}, {30, 17, 17, 30, 16, 16, 16},
            {14, 17, 17, 17, 21, 18, 13}, {30, 17, 17, 30, 20, 18, 17}, {15, 16, 16, 14, 1, 1, 30}, {31, 4, 4, 4, 4, 4, 4},
            {17, 17, 17, 17, 17, 17, 14}, {17, 17, 17, 17, 17, 10, 4}, {17, 17, 17, 21, 21, 21, 10}, {17, 17, 10, 4, 10, 17, 17},
            {17, 17, 17, 10, 4, 4, 4}, {31, 1, 2, 4, 8, 16, 31}, {24, 25, 2, 4, 8, 19, 3}, {0, 0, 0, 31, 0, 0, 0}};

    private static int cols(char c) { return c == ':' ? 1 : c == ' ' ? 2 : 5; }

    /** Draws s centred on cx with its top at y. pitch is the distance between dots; ghost lights unlit dots faintly. */
    static void draw(Pen p, String s, float cx, float y, float pitch, int col, float ghost) {
        int n = -1;
        for (char c : s.toCharArray()) n += cols(c) + 1;
        float x = cx - (n - 1) * pitch / 2, r = pitch * .41f;
        int dim = Pen.alpha(col, ghost);
        for (char c : s.toCharArray()) {
            int k = KEYS.indexOf(c), w = cols(c);
            for (int j = 0; j < 7; j++) for (int i = 0; i < w; i++) {
                boolean on = c == ':' ? j == 2 || j == 4 : k >= 0 && (ROWS[k][j] >> 4 - i & 1) == 1;
                if (on || ghost > 0 && c != ' ' && c != ':') p.dot(x + i * pitch, y + j * pitch, r, on ? col : dim);
            }
            x += (w + 1) * pitch;
        }
    }
}
