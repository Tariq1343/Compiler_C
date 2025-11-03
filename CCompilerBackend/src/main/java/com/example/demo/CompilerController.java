package com.example.demo;

import org.springframework.web.bind.annotation.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173") // Frontend (Vite)
public class CompilerController {

    @PostMapping("/compile")
    public Map<String, String> compileAndRun(@RequestBody Map<String, String> payload) {
        Map<String, String> result = new HashMap<>();
        String code = payload.get("code");
        String stdin = payload.getOrDefault("stdin", "");

        try {
            // ✅ Use a persistent directory for speed
            Path tempDir = Paths.get(System.getProperty("java.io.tmpdir"), "fast_c_runner");
            Files.createDirectories(tempDir);

            // ✅ Unique file names each run (prevents "Permission denied")
            String uniqueId = UUID.randomUUID().toString().substring(0, 8);
            Path sourceFile = tempDir.resolve("program_" + uniqueId + ".c");
            Path exeFile = tempDir.resolve("program_" + uniqueId + ".exe");

            Files.write(sourceFile, code.getBytes(StandardCharsets.UTF_8));

            // ✅ Optimized GCC compile command
            ProcessBuilder compileBuilder = new ProcessBuilder(
                    "gcc",
                    "-O2", "-pipe", "-static", "-s", // performance flags
                    sourceFile.toString(),
                    "-o", exeFile.toString(),
                    "-std=c11",
                    "-lm"
            );

            compileBuilder.redirectErrorStream(true);
            Process compileProcess = compileBuilder.start();
            String compileOutput = new String(compileProcess.getInputStream().readAllBytes());
            int compileExitCode = compileProcess.waitFor();

            // ✅ Check for compile errors
            if (compileExitCode != 0) {
                result.put("errors", compileOutput);
                return result;
            }

            // ✅ Run compiled program safely
            ProcessBuilder runBuilder = new ProcessBuilder(exeFile.toString());
            runBuilder.directory(tempDir.toFile());
            runBuilder.redirectErrorStream(true);

            long startTime = System.currentTimeMillis();
            Process runProcess = runBuilder.start();

            // ✅ If input provided, send it to stdin
            if (!stdin.isBlank()) {
                try (BufferedWriter writer = new BufferedWriter(
                        new OutputStreamWriter(runProcess.getOutputStream()))) {
                    writer.write(stdin);
                    writer.newLine();
                    writer.flush();
                }
            }

            // ✅ Capture output efficiently
            StringBuilder outputBuilder = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(runProcess.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    outputBuilder.append(line).append("\n");
                }
            }

            // ✅ Timeout (2 seconds)
            boolean finished = runProcess.waitFor(2, java.util.concurrent.TimeUnit.SECONDS);
            if (!finished) {
                runProcess.destroyForcibly();
                result.put("errors", "⏱️ Program took too long (possible infinite loop).");
                return result;
            }

            long duration = System.currentTimeMillis() - startTime;
            result.put("output", outputBuilder.toString());
            result.put("errors", "");
            result.put("executionTime", duration + " ms");

            // ✅ Cleanup (non-blocking delete)
            new Thread(() -> {
                try {
                    Files.deleteIfExists(sourceFile);
                    Files.deleteIfExists(exeFile);
                } catch (Exception ignore) {}
            }).start();

        } catch (Exception e) {
            result.put("errors", "Server error: " + e.getMessage());
        }

        return result;
    }
}
