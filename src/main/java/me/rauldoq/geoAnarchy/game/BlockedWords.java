package me.rauldoq.geoAnarchy.game;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * t146: the server's blocked words for the free text players write (the war cry here; GeoUltra's /bio keeps a copy of
 * this same class and rule). The list is palavras-bloqueadas.txt, UTF-8, one entry a line; lines starting with "#" and
 * blank lines are skipped; an entry is one word, and one ending in "*" blocks every word that starts with it.
 * <p>
 * Text and entries are read alike: lowercase, accents dropped; 0 1 3 4 5 7 @ $ read as o i e a s t a s; any other
 * non-letter is a space; runs of single letters join ("p o r r a" is "porra"); then a letter repeated in a row counts
 * once ("porraaa" and "porra" are both "pora"; the join comes first so the spaced form squeezes the same way). A word of
 * the text is blocked when it equals an entry or starts with a "*" entry. The file is read again when it changes.
 */
public final class BlockedWords {

    private static final String LEET = "013457@$";
    private static final String READ_AS = "oieastas";

    private final File file;
    private final Logger logger;
    private long stamp = Long.MIN_VALUE;
    private Set<String> words = Set.of();
    private List<String> starts = List.of();

    /** The list in this file, read when first used and again whenever its modified time changes. */
    public BlockedWords(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    /** A fixed list from these lines (tests). */
    static BlockedWords of(List<String> lines) {
        BlockedWords list = new BlockedWords(null, null);
        list.load(lines);
        return list;
    }

    /** True when a word of this text is on the list. */
    public synchronized boolean blocks(String text) {
        refresh();
        for (String word : normalize(text).split(" ")) {
            if (words.contains(word)) {
                return true;
            }
            for (String start : starts) {
                if (word.startsWith(start)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** How many entries the list has now. */
    public synchronized int size() {
        refresh();
        return words.size() + starts.size();
    }

    /** The text as the list reads it: see the class comment. Words are separated by one space. */
    public static String normalize(String text) {
        String plain = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        StringBuilder spaced = new StringBuilder(plain.length());
        for (char c : plain.toCharArray()) {
            int leet = LEET.indexOf(c);
            char read = leet >= 0 ? READ_AS.charAt(leet) : c;
            spaced.append(Character.isLetter(read) ? read : ' ');
        }
        StringBuilder joined = new StringBuilder(spaced.length());
        String previous = "";
        for (String word : spaced.toString().trim().split(" +")) {
            if (joined.length() > 0 && !(word.length() == 1 && previous.length() == 1)) {
                joined.append(' ');
            }
            joined.append(word);
            previous = word;
        }
        return joined.toString().replaceAll("(\\p{L})\\1+", "$1");
    }

    private void refresh() {
        if (file == null) {
            return;
        }
        long modified = file.lastModified();   // 0 when the file is missing: an empty list
        if (modified == stamp) {
            return;
        }
        stamp = modified;
        try {
            load(modified == 0 ? List.of() : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8));
        } catch (IOException error) {
            logger.warning("Could not read " + file.getName() + " (kept the words read before): " + error);
        }
    }

    private void load(List<String> lines) {
        Set<String> exact = new HashSet<>();
        List<String> prefixes = new ArrayList<>();
        for (String line : lines) {
            String entry = line.replace("﻿", "").strip();
            if (entry.isEmpty() || entry.startsWith("#")) {
                continue;
            }
            boolean prefix = entry.endsWith("*");
            String word = normalize(prefix ? entry.substring(0, entry.length() - 1) : entry);
            if (word.isEmpty() || word.contains(" ")) {
                continue;   // one word a line: anything else would never match a word
            }
            if (prefix) {
                prefixes.add(word);
            } else {
                exact.add(word);
            }
        }
        words = exact;
        starts = prefixes;
    }
}
