// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Application;
import android.net.Uri;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 35)
public class CorruptedBackupRestoreTest {
    private static final String RECIPE = "{\"name\":\"Poha\",\"chef\":\"Mom\"}";
    private static final String VALID = "{\"recipes\":[" + RECIPE + "]}";

    @Rule public TemporaryFolder temp = new TemporaryFolder();

    private BackupHelper.BackupBundle restore(byte[] bytes) throws Exception {
        File file = temp.newFile();
        Files.write(file.toPath(), bytes);
        return BackupHelper.importFullBackup(RuntimeEnvironment.getApplication(), Uri.fromFile(file));
    }

    private static byte[] archive(String json) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("recipe_photos/test.jpg"));
            zip.write(new byte[]{1, 2, 3});
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("backup.json"));
            zip.write(json.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    @Test
    public void invalidZipAndTruncatedDirectoryRejectEvenAReadableManifest() throws Exception {
        assertTrue(restore(new byte[]{'P', 'K', 3, 4, 0}).isEmpty());
        byte[] complete = archive(VALID);
        assertTrue(restore(Arrays.copyOf(complete, complete.length - 22)).isEmpty());
    }

    @Test
    public void rejectsMalformedJsonAndTrailingContent() throws Exception {
        assertTrue(restore("{\"recipes\":[".getBytes(StandardCharsets.UTF_8)).isEmpty());
        assertTrue(restore((VALID + " trailing").getBytes(StandardCharsets.UTF_8)).isEmpty());
        assertTrue(restore(archive("{recipes:[" + RECIPE + "]}")).isEmpty());
    }

    @Test
    public void missingFieldsNeverReturnAPartialRestore() throws Exception {
        for (String json : new String[]{
                "{\"recipes\":[" + RECIPE + ",{\"name\":\"Missing chef\"}]}",
                "{\"recipes\":[{\"chef\":\"Mom\"}," + RECIPE + "]}",
                "{\"recipes\":[" + RECIPE + "],\"mealPlans\":[{\"dayOfWeek\":\"Mon\"}]}",
                "{\"recipes\":[" + RECIPE + "],\"groceryItems\":[{\"name\":null}]}",
                "{\"recipes\":[" + RECIPE + "],\"pantryItems\":[{\"name\":\"  \"}]}",
                "{\"recipes\":[" + RECIPE + "],\"labels\":[{}]}",
                "{\"recipes\":[" + RECIPE + "],\"groceryItems\":{}}",
                "{\"version\":3,\"pantryItems\":[{\"name\":\"Salt\"}]}"
        }) {
            assertTrue(json, restore(json.getBytes(StandardCharsets.UTF_8)).isEmpty());
        }
    }

    @Test
    public void failedArchivesRemoveOnlyTheirOwnMedia() throws Exception {
        File photos = temp.newFolder("photos");
        File cache = temp.newFolder("cache");
        File existing = new File(photos, "existing.jpg");
        byte[] original = {7, 8, 9};
        Files.write(existing.toPath(), original);
        for (String json : new String[]{"{", "{\"recipes\":[" + RECIPE + ",{}]}", "[]"}) {
            BackupHelper.BackupBundle bundle = BackupHelper.importZip(
                    new ByteArrayInputStream(archive(json)), cache, photos, null);
            assertTrue(bundle.isEmpty());
            assertArrayEquals(new String[]{"existing.jpg"}, photos.list());
            assertArrayEquals(original, Files.readAllBytes(existing.toPath()));
            assertArrayEquals(new String[0], cache.list());
        }
    }

    @Test
    public void validZipAndLegacyArrayStillRestore() throws Exception {
        assertEquals("Poha", restore(archive(VALID)).recipes.get(0).getName());
        String legacy = "[{\"name\":\"Idli\",\"chefName\":\"Dad\"}]";
        assertEquals("Dad", restore(legacy.getBytes(StandardCharsets.UTF_8)).recipes.get(0).getChef());
    }
}
