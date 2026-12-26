package com.veilcoremodels.resourcepack;

import com.veilcoremodels.bbmodel.BBTexture;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.logging.Logger;

public class TextureExtractor {

    private final Logger logger;

    public TextureExtractor(Logger logger) {
        this.logger = logger;
    }

    public void extract(List<BBTexture> textures, String modelId, File textureDir, Path bbmodelPath) {
        textureDir.mkdirs();

        for (int i = 0; i < textures.size(); i++) {
            BBTexture tex = textures.get(i);
            String source = tex.getSource();
            if (source == null || source.isEmpty()) {
                if (bbmodelPath != null) {
                    tryExtractFromFile(tex, modelId, textureDir, bbmodelPath);
                }
                continue;
            }

            if (source.startsWith("data:") || source.matches("^[A-Za-z0-9+/=\\s]+$")) {
                extractBase64(tex, source, modelId, textureDir);
            } else {
                extractFileReference(tex, source, modelId, textureDir, bbmodelPath);
            }
        }
    }

    private void extractBase64(BBTexture tex, String source, String modelId, File textureDir) {
        String base64Data = source;
        if (base64Data.contains(",")) {
            base64Data = base64Data.substring(base64Data.indexOf(",") + 1);
        }

        try {
            byte[] imageBytes = Base64.getDecoder().decode(base64Data);
            String fileName = sanitizeName(tex.getName());
            if (!fileName.endsWith(".png")) fileName += ".png";

            File outFile = new File(textureDir, fileName);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                fos.write(imageBytes);
            }
        } catch (Exception e) {
            logger.warning("Failed to extract texture " + tex.getName() + " for " + modelId + ": " + e.getMessage());
        }
    }

    private void extractFileReference(BBTexture tex, String source, String modelId, File textureDir, Path bbmodelPath) {
        if (bbmodelPath == null) {
            logger.warning("Cannot resolve file-reference texture " + tex.getName() + " for " + modelId + " (no source path)");
            return;
        }

        Path bbmodelDir = bbmodelPath.getParent();
        if (bbmodelDir == null) return;

        String refName = source.replace("\\", "/");
        if (refName.contains("/")) {
            refName = refName.substring(refName.lastIndexOf("/") + 1);
        }

        Path texFile = bbmodelDir.resolve(refName);
        if (!Files.exists(texFile)) {
            if (!refName.endsWith(".png")) {
                texFile = bbmodelDir.resolve(refName + ".png");
            }
        }

        if (Files.exists(texFile)) {
            try {
                String fileName = sanitizeName(tex.getName());
                if (!fileName.endsWith(".png")) fileName += ".png";
                File outFile = new File(textureDir, fileName);
                Files.copy(texFile, outFile.toPath());
                logger.info("Copied file-reference texture " + refName + " for " + modelId);
            } catch (IOException e) {
                logger.warning("Failed to copy texture " + refName + " for " + modelId + ": " + e.getMessage());
            }
        } else {
            logger.warning("File-reference texture not found: " + texFile + " for " + modelId);
        }
    }

    private void tryExtractFromFile(BBTexture tex, String modelId, File textureDir, Path bbmodelPath) {
        Path bbmodelDir = bbmodelPath.getParent();
        if (bbmodelDir == null) return;

        String texName = tex.getName();
        if (texName == null) return;
        if (!texName.endsWith(".png")) texName += ".png";

        Path texFile = bbmodelDir.resolve(texName);
        if (Files.exists(texFile)) {
            try {
                String fileName = sanitizeName(tex.getName());
                if (!fileName.endsWith(".png")) fileName += ".png";
                File outFile = new File(textureDir, fileName);
                Files.copy(texFile, outFile.toPath());
                logger.info("Found adjacent texture file " + texName + " for " + modelId);
            } catch (IOException e) {
                logger.warning("Failed to copy adjacent texture " + texName + " for " + modelId + ": " + e.getMessage());
            }
        }
    }

    public static String sanitizeName(String name) {
        if (name == null) return "texture";
        name = name.toLowerCase().replaceAll("[^a-z0-9_.]", "_");
        if (name.endsWith(".png")) {
            name = name.substring(0, name.length() - 4);
        }
        return name;
    }
}
