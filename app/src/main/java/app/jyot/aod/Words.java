package app.jyot.aod;

/** The time as people say it, in English and in Hindi. */
final class Words {
    private static final String[] EN = {"twelve", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven"};
    private static final String[] TEEN = {"", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
            "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
    private static final String[] TENS = {"", "", "twenty", "thirty", "forty", "fifty"};
    static final String[] HI = {"बारह", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ", "दस", "ग्यारह", "बारह",
            "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस", "बीस", "इक्कीस", "बाईस", "तेईस", "चौबीस", "पच्चीस",
            "छब्बीस", "सत्ताईस", "अट्ठाईस", "उनतीस", "तीस", "इकतीस", "बत्तीस", "तैंतीस", "चौंतीस", "पैंतीस", "छत्तीस", "सैंतीस",
            "अड़तीस", "उनतालीस", "चालीस", "इकतालीस", "बयालीस", "तैंतालीस", "चौवालीस", "पैंतालीस", "छियालीस", "सैंतालीस",
            "अड़तालीस", "उनचास", "पचास", "इक्यावन", "बावन", "तिरपन", "चौवन", "पचपन", "छप्पन", "सत्तावन", "अट्ठावन", "उनसठ"};

    static String[] english(int h, int m) {
        String hr = EN[h % 12], nx = EN[(h + 1) % 12];
        if (m == 0) return new String[]{hr, "o'clock"};
        if (m == 15) return new String[]{"quarter", "past", hr};
        if (m == 30) return new String[]{"half", "past", hr};
        if (m == 45) return new String[]{"quarter", "to", nx};
        if (m < 10) return new String[]{hr, "oh " + TEEN[m]};
        if (m < 20) return new String[]{hr, TEEN[m]};
        return m % 10 == 0 ? new String[]{hr, TENS[m / 10]} : new String[]{hr, TENS[m / 10], TEEN[m % 10]};
    }

    /** Uses सवा, साढ़े, पौने, डेढ़ and ढाई the way they are really spoken. */
    static String[] hindi(int h, int m) {
        int k = h % 12 == 0 ? 12 : h % 12, n = k % 12 + 1;
        if (m == 0) return new String[]{HI[k], "बजे"};
        if (m == 15) return k == 1 ? new String[]{"सवा", "बजे"} : new String[]{"सवा", HI[k], "बजे"};
        if (m == 30) return k == 1 ? new String[]{"डेढ़", "बजे"} : k == 2 ? new String[]{"ढाई", "बजे"} : new String[]{"साढ़े", HI[k], "बजे"};
        if (m == 45) return n == 1 ? new String[]{"पौन", "बजे"} : new String[]{"पौने", HI[n], "बजे"};
        return new String[]{HI[k] + " बजकर", HI[m], "मिनट"};
    }

    static String nagari(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (char c : s.toCharArray()) b.append(c >= '0' && c <= '9' ? (char) (c - '0' + 0x966) : c);
        return b.toString();
    }
}
