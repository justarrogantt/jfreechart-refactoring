/* ======================================================
 * JFreeChart : a chart library for the Java(tm) platform
 * ======================================================
 *
 * (C) Copyright 2000-present, by David Gilbert and Contributors.
 *
 * Project Info:  https://www.jfree.org/jfreechart/index.html
 *
 * This library is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation; either version 2.1 of the License, or
 * (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301,
 * USA.
 *
 * [Oracle and Java are registered trademarks of Oracle and/or its affiliates.
 * Other names may be trademarks of their respective owners.]
 */

package org.jfree.chart;

import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.io.File;
import java.io.IOException;
import java.util.ResourceBundle;
import java.util.function.Supplier;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Implements the chart panel's clipboard and PNG export commands. */
final class ChartPanelExport {

    private ChartPanelExport() {
    }

    static void copy(ChartPanel panel, Supplier<JFreeChart> chart) {
        copy(panel, chart, Toolkit.getDefaultToolkit().getSystemClipboard());
    }

    static void copy(ChartPanel panel, Supplier<JFreeChart> chart,
            Clipboard clipboard) {
        Insets insets = panel.getInsets();
        int width = panel.getWidth() - insets.left - insets.right;
        int height = panel.getHeight() - insets.top - insets.bottom;
        ChartTransferable selection = new ChartTransferable(chart.get(),
                width, height, panel.getMinimumDrawWidth(),
                panel.getMinimumDrawHeight(), panel.getMaximumDrawWidth(),
                panel.getMaximumDrawHeight(), true);
        clipboard.setContents(selection, null);
    }

    static void savePng(ChartPanel panel, Supplier<JFreeChart> chart,
            File directory, ResourceBundle resources, JFileChooser chooser)
            throws IOException {
        chooser.setCurrentDirectory(directory);
        FileNameExtensionFilter filter = new FileNameExtensionFilter(
                resources.getString("PNG_Image_Files"), "png");
        chooser.addChoosableFileFilter(filter);
        chooser.setFileFilter(filter);

        if (chooser.showSaveDialog(panel) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        String filename = chooser.getSelectedFile().getPath();
        if (panel.isEnforceFileExtensions() && !filename.endsWith(".png")) {
            filename += ".png";
        }
        ChartUtils.saveChartAsPNG(new File(filename), chart.get(),
                panel.getWidth(), panel.getHeight());
    }
}
