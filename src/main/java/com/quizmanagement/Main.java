package com.quizmanagement;

public class Main {
    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            try {
                javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName());
                var db = new com.quizmanagement.repository.Database(java.nio.file.Path.of(
                        System.getProperty("quiz.db", "database/quiz.db")));
                new com.quizmanagement.ui.AppFrame(db).setVisible(true);
            } catch (Exception e) {
                javax.swing.JOptionPane.showMessageDialog(null, e.getMessage(), "Startup failed",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
