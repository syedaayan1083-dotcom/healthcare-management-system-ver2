package utils;

public final class Fmt {

    private Fmt() {}

    // 50000 -> "Rs 50,000"      1250.5 -> "Rs 1,250.50"
    public static String money(double v) {
        return (v == Math.rint(v) ? String.format("Rs %,.0f", v) : String.format("Rs %,.2f", v));
    }

    // 1500.0 -> "1500"   (for text fields)
    public static String plain(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
