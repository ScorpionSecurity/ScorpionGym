package Utils;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import javax.swing.JFileChooser;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Exporta una tabla a CSV que Excel abre con acentos correctos. */
public final class CsvExport {

    private CsvExport() {
    }

    public static void export(java.awt.Component parent, JTable table, String suggestedName) {
        if (table.getRowCount() == 0) {
            Dialogs.warning("No hay datos para exportar. Consulte el reporte primero.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar reporte");
        chooser.setFileFilter(new FileNameExtensionFilter("Archivo CSV (Excel)", "csv"));
        chooser.setSelectedFile(new File(suggestedName.replaceAll("[^A-Za-z0-9_ -]", "") + ".csv"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(Files.newOutputStream(file.toPath()),
                StandardCharsets.UTF_8))) {
            out.print('﻿');
            StringBuilder head = new StringBuilder();
            for (int c = 0; c < table.getColumnCount(); c++) {
                head.append(c > 0 ? "," : "").append(cell(table.getColumnName(c)));
            }
            out.println(head);
            for (int r = 0; r < table.getRowCount(); r++) {
                StringBuilder line = new StringBuilder();
                for (int c = 0; c < table.getColumnCount(); c++) {
                    Object v = table.getValueAt(r, c);
                    line.append(c > 0 ? "," : "").append(cell(v == null ? "" : v.toString()));
                }
                out.println(line);
            }
            Dialogs.info("Reporte guardado en:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            Dialogs.error("No se pudo guardar el archivo: " + e.getMessage());
        }
    }

    private static String cell(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
