
package edu.java.app.reports;

import edu.java.app.model.*;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class ReportGenerator {

    private ReportGenerator() {
    }

    // =====================================================
    // ОБЩИЙ ОТЧЁТ ПО ВСЕМ ГРУППАМ
    // =====================================================

    public static Path createHtml(
            String title,
            List<MusicGroup> groups
    ) throws Exception {

        StringBuilder h = new StringBuilder();

        h.append("""
                <!DOCTYPE html>
                <html lang="ru">
                <head>
                <meta charset="UTF-8">
                <title>Отчёт</title>
                <style>
                body {
                    font: 15px Arial, sans-serif;
                    margin: 40px;
                    color: #263247;
                }
                h1 { color: #344b78; }
                table {
                    border-collapse: collapse;
                    width: 100%;
                    margin-bottom: 25px;
                }
                th, td {
                    border: 1px solid #ccd3df;
                    padding: 9px;
                    text-align: left;
                }
                th { background: #e8edf7; }
                </style>
                </head>
                <body>
                """);

        h.append("<h1>Отчёт: ")
                .append(escape(title))
                .append("</h1>");

        h.append("<p>Сформировано: ")
                .append(java.time.LocalDateTime.now())
                .append("</p>");

        h.append("""
                <table>
                <tr>
                <th>№</th>
                <th>Группа</th>
                <th>Рейтинг</th>
                <th>Хит</th>
                <th>Год</th>
                <th>Лидер</th>
                </tr>
                """);

        int i = 1;

        for (MusicGroup g : groups) {
            h.append("<tr>")
                    .append("<td>").append(i++).append("</td>")
                    .append("<td>").append(escape(g.getName())).append("</td>")
                    .append("<td>").append(g.getRating()).append("</td>")
                    .append("<td>").append(escape(g.getHit())).append("</td>")
                    .append("<td>").append(g.getYear()).append("</td>")
                    .append("<td>").append(escape(g.getLeader())).append("</td>")
                    .append("</tr>");
        }

        h.append("</table></body></html>");

        return writeReport(h, "musiclist-report-");
    }

    // =====================================================
    // ОТДЕЛЬНЫЙ ОТЧЁТ ПО ОДНОЙ ГРУППЕ
    // =====================================================

    public static Path createGroupDetailsHtml(
            MusicGroup group
    ) throws Exception {

        StringBuilder h = new StringBuilder();

        h.append("""
                <!DOCTYPE html>
                <html lang="ru">
                <head>
                <meta charset="UTF-8">
                <title>Карточка музыкальной группы</title>
                <style>
                body {
                    font-family: Arial, sans-serif;
                    color: #263247;
                    margin: 40px auto;
                    max-width: 1000px;
                    padding: 0 25px;
                    line-height: 1.5;
                }
                h1 {
                    color: #344b78;
                    border-bottom: 3px solid #9aaccb;
                    padding-bottom: 12px;
                }
                h2 {
                    color: #344b78;
                    margin-top: 35px;
                    border-bottom: 1px solid #ccd3df;
                    padding-bottom: 7px;
                }
                table {
                    border-collapse: collapse;
                    width: 100%;
                    margin-top: 12px;
                }
                th, td {
                    border: 1px solid #ccd3df;
                    padding: 10px;
                    text-align: left;
                }
                th { background: #e8edf7; }
                .info {
                    background: #f3f5fa;
                    padding: 18px;
                    border-radius: 8px;
                }
                .empty {
                    color: #777;
                    font-style: italic;
                }
                .date {
                    color: #777;
                    font-size: 13px;
                    margin-top: 20px;
                }
                @media print {
                    body {
                        margin: 15mm;
                        max-width: none;
                    }
                    h2 {
                        break-after: avoid;
                    }
                    tr {
                        break-inside: avoid;
                    }
                }
                </style>
                </head>
                <body>
                """);

        // Основная информация
        h.append("<h1>")
                .append(escape(group.getName()))
                .append("</h1>");

        h.append("<div class='info'>");

        h.append("<p><b>Рейтинг:</b> ")
                .append(group.getRating())
                .append("</p>");

        h.append("<p><b>Хит:</b> ")
                .append(escape(group.getHit()))
                .append("</p>");

        h.append("<p><b>Год основания:</b> ")
                .append(group.getYear())
                .append("</p>");

        h.append("<p><b>Лидер:</b> ")
                .append(escape(group.getLeader()))
                .append("</p>");

        h.append("</div>");

        // Участники
        h.append("<h2>Участники</h2>");

        if (group.getMembers().isEmpty()) {

            h.append("<p class='empty'>")
                    .append("Информация об участниках отсутствует.")
                    .append("</p>");

        } else {

            h.append("""
                    <table>
                    <tr>
                    <th>ФИО</th>
                    <th>Дата рождения</th>
                    <th>Роль</th>
                    </tr>
                    """);

            for (GroupMember member : group.getMembers()) {

                h.append("<tr>")
                        .append("<td>")
                        .append(escape(member.getFullName()))
                        .append("</td>")
                        .append("<td>")
                        .append(escape(member.getBirthDate()))
                        .append("</td>")
                        .append("<td>")
                        .append(escape(member.getRole()))
                        .append("</td>")
                        .append("</tr>");
            }

            h.append("</table>");
        }

        // Концертные туры
        h.append("<h2>Концертные туры</h2>");

        if (group.getTours().isEmpty()) {

            h.append("<p class='empty'>")
                    .append("Информация о турах отсутствует.")
                    .append("</p>");

        } else {

            h.append("""
                    <table>
                    <tr>
                    <th>Дата</th>
                    <th>Город</th>
                    <th>Время шоу</th>
                    </tr>
                    """);

            for (TourEvent tour : group.getTours()) {

                h.append("<tr>")
                        .append("<td>")
                        .append(escape(tour.getDate()))
                        .append("</td>")
                        .append("<td>")
                        .append(escape(tour.getCity()))
                        .append("</td>")
                        .append("<td>")
                        .append(escape(tour.getShowTime()))
                        .append("</td>")
                        .append("</tr>");
            }

            h.append("</table>");
        }

        // Репертуар
        h.append("<h2>Репертуар</h2>");

        if (group.getRepertoire().isEmpty()) {

            h.append("<p class='empty'>")
                    .append("Информация о репертуаре отсутствует.")
                    .append("</p>");

        } else {

            h.append("""
                    <table>
                    <tr>
                    <th>Название песни</th>
                    <th>Плейлист</th>
                    </tr>
                    """);

            for (Song song : group.getRepertoire()) {

                h.append("<tr>")
                        .append("<td>")
                        .append(escape(song.getTitle()))
                        .append("</td>")
                        .append("<td>")
                        .append(escape(song.getPlaylist()))
                        .append("</td>")
                        .append("</tr>");
            }

            h.append("</table>");
        }

        h.append("<p class='date'>")
                .append("Отчёт сформирован: ")
                .append(java.time.LocalDateTime.now())
                .append("</p>");

        h.append("</body></html>");

        return writeReport(h, "musiclist-group-");
    }

    // =====================================================
    // ЗАПИСЬ HTML-ФАЙЛА
    // =====================================================

    private static Path writeReport(
            StringBuilder html,
            String prefix
    ) throws Exception {

        Path path = Files.createTempFile(
                prefix,
                ".html"
        );

        Files.writeString(
                path,
                html,
                StandardCharsets.UTF_8
        );

        return path;
    }

    // =====================================================
    // ЭКРАНИРОВАНИЕ HTML
    // =====================================================

    private static String escape(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
