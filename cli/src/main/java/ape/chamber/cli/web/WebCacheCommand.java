package ape.chamber.cli.web;

import ape.chamber.config.ChamberHome;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Command(name = "cache", description = "Web search cache operations",
         mixinStandardHelpOptions = true,
         subcommands = {WebCacheCommand.StatsCommand.class, WebCacheCommand.ClearCommand.class})
public class WebCacheCommand implements Runnable {

    @ParentCommand
    WebCommand parent;

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }

    @Command(name = "stats", description = "Show cache statistics", mixinStandardHelpOptions = true)
    public static class StatsCommand implements Runnable {

        @ParentCommand
        private WebCacheCommand parent;

        @Override
        public void run() {
            try {
                ChamberHome home = new ChamberHome(parent.parent.parent.chamberHome);
                Path cacheDir = home.webCacheDir();

                if (!Files.isDirectory(cacheDir)) {
                    System.out.println("Cache directory does not exist: " + cacheDir);
                    return;
                }

                long fileCount = 0;
                long totalSize = 0;

                try (DirectoryStream<Path> stream = Files.newDirectoryStream(cacheDir, "*.json")) {
                    for (Path file : stream) {
                        fileCount++;
                        totalSize += Files.size(file);
                    }
                }

                System.out.println("Cache directory: " + cacheDir);
                System.out.println("Cached entries:  " + fileCount);
                System.out.println("Total size:      " + formatSize(totalSize));
            } catch (Exception e) {
                System.err.println("Error reading cache stats: " + e.getMessage());
            }
        }

        private static String formatSize(long bytes) {
            if (bytes < 1024) return bytes + " B";
            if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
            return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        }
    }

    @Command(name = "clear", description = "Clear the web search cache", mixinStandardHelpOptions = true)
    public static class ClearCommand implements Runnable {

        @ParentCommand
        private WebCacheCommand parent;

        @Override
        public void run() {
            try {
                ChamberHome home = new ChamberHome(parent.parent.parent.chamberHome);
                Path cacheDir = home.webCacheDir();

                if (!Files.isDirectory(cacheDir)) {
                    System.out.println("Cache directory does not exist");
                    return;
                }

                long deleted = 0;
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(cacheDir, "*.json")) {
                    for (Path file : stream) {
                        Files.deleteIfExists(file);
                        deleted++;
                    }
                }

                System.out.println("Cleared " + deleted + " cached entries");
            } catch (IOException e) {
                System.err.println("Error clearing cache: " + e.getMessage());
            }
        }
    }
}
