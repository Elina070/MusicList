package edu.java.app.files;

import edu.java.app.model.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** TXT import/export: one physical row represents one music group. */
public class TextFileManager {
    private static final String MEMBERS = "[УЧАСТНИКИ]";
    private static final String TOURS = "[ТУРЫ]";
    private static final String REPERTOIRE = "[РЕПЕРТУАР]";
    private static final String HEADER = "Название;Рейтинг;Хит;Год основания;Лидер;[УЧАСТНИКИ];ФИО;Дата рождения;Роль;[ТУРЫ];Дата;Город;Время шоу;[РЕПЕРТУАР];Песня;Плейлист";

    public static void export(Path file, List<MusicGroup> groups) throws Exception {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (MusicGroup g : groups) {
            List<String> fields = new ArrayList<>();
            add(fields, g.getName(), String.valueOf(g.getRating()), g.getHit(), String.valueOf(g.getYear()), g.getLeader(), MEMBERS);
            for (GroupMember m : g.getMembers()) add(fields, m.getFullName(), m.getBirthDate(), m.getRole());
            fields.add(TOURS);
            for (TourEvent t : g.getTours()) add(fields, t.getDate(), t.getCity(), t.getShowTime());
            fields.add(REPERTOIRE);
            for (Song s : g.getRepertoire()) add(fields, s.getTitle(), s.getPlaylist());
            lines.add(encode(fields));
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    public static List<MusicGroup> read(Path file) throws Exception {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty()) return new ArrayList<>();
        List<MusicGroup> result = new ArrayList<>();
        for (int lineNo = 1; lineNo < lines.size(); lineNo++) {
            String line = lines.get(lineNo);
            if (line.isBlank()) continue;
            List<String> p = decode(line);
            if (p.size() < 5) throw new IllegalArgumentException("Строка " + (lineNo + 1) + ": недостаточно основных полей группы.");
            MusicGroup group;
            try {
                group = new MusicGroup(0, p.get(0), Integer.parseInt(p.get(1)), p.get(2), Integer.parseInt(p.get(3)), p.get(4));
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException("Строка " + (lineNo + 1) + ": проверьте рейтинг и год основания.", ex);
            }
            int i = 5;
            if (i < p.size() && MEMBERS.equals(p.get(i))) {
                i++;
                while (i < p.size() && !TOURS.equals(p.get(i))) {
                    if (i + 2 >= p.size()) throw malformed(lineNo);
                    group.getMembers().add(new GroupMember(p.get(i), p.get(i + 1), p.get(i + 2)));
                    i += 3;
                }
            }
            if (i < p.size() && TOURS.equals(p.get(i))) {
                i++;
                while (i < p.size() && !REPERTOIRE.equals(p.get(i))) {
                    if (i + 2 >= p.size()) throw malformed(lineNo);
                    group.getTours().add(new TourEvent(p.get(i), p.get(i + 1), p.get(i + 2)));
                    i += 3;
                }
            }
            if (i < p.size() && REPERTOIRE.equals(p.get(i))) {
                i++;
                while (i < p.size()) {
                    if (i + 1 >= p.size()) throw malformed(lineNo);
                    group.getRepertoire().add(new Song(p.get(i), p.get(i + 1)));
                    i += 2;
                }
            }
            if (i != p.size()) throw new IllegalArgumentException("Строка " + (lineNo + 1) + ": нарушен порядок секций или неизвестный маркер.");
            result.add(group);
        }
        return result;
    }

    private static IllegalArgumentException malformed(int lineNo) {
        return new IllegalArgumentException("Строка " + (lineNo + 1) + ": неполная запись в одной из секций.");
    }
    private static void add(List<String> fields, String... values) {
        for (String value : values) fields.add(value == null ? "" : value);
    }
    private static String encode(List<String> fields) {
        List<String> encoded = new ArrayList<>();
        for (String value : fields) {
            String v = value == null ? "" : value;
            if (v.contains(";") || v.contains("\"") || v.contains("\n") || v.contains("\r"))
                v = "\"" + v.replace("\"", "\"\"") + "\"";
            encoded.add(v);
        }
        return String.join(";", encoded);
    }
    private static List<String> decode(String line) {
        List<String> out = new ArrayList<>(); StringBuilder value = new StringBuilder(); boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '\"') { value.append('\"'); i++; }
                else quoted = !quoted;
            } else if (c == ';' && !quoted) { out.add(value.toString()); value.setLength(0); }
            else value.append(c);
        }
        if (quoted) throw new IllegalArgumentException("Незакрытая кавычка в строке импорта.");
        out.add(value.toString()); return out;
    }
}
