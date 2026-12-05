package com.ovo.chats;

/** 取名字首字的拼音首字母，失败就归到 # */
public final class Pinyin {
    private static android.icu.text.Transliterator trans;

    public static String initial(String name) {
        if (name == null || name.trim().isEmpty()) return "#";
        String s = name.trim();
        char c0 = s.charAt(0);
        if (c0 < 128) {
            if (Character.isLetter(c0)) return String.valueOf(Character.toUpperCase(c0));
            return "#";
        }
        try {
            if (trans == null) trans = android.icu.text.Transliterator.getInstance("Han-Latin");
            String latin = trans.transliterate(s.substring(0, 1));
            for (int i = 0; i < latin.length(); i++) {
                char c = latin.charAt(i);
                if (c >= 'a' && c <= 'z') return String.valueOf(Character.toUpperCase(c));
                if (c >= 'A' && c <= 'Z') return String.valueOf(c);
            }
        } catch (Throwable ignored) {}
        return "#";
    }
}
