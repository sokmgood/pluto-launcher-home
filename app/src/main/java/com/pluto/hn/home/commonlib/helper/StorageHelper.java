/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */



package com.pluto.hn.home.commonlib.helper;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.location.Location;
import android.net.Uri;
import android.os.Environment;
import android.os.StatFs;
import android.provider.MediaStore;
import android.util.LruCache;
import android.util.Size;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.RawRes;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.utils.Logger;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class StorageHelper {

    private static final String TAG = StorageHelper.class.getSimpleName();
    public static final String DCIM =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM).toString();

    public static final String DIRECTORY = DCIM + "/FrontDoor";
    public static final String MIME_TYPE_JPEG = "image/jpeg";
    public static final String MIME_TYPE_GIF = "image/gif";
    public static final File DIRECTORY_FILE = new File(DIRECTORY);
    public static final String JPEG_POSTFIX = ".jpg";
    public static final String GIF_POSTFIX = ".gif";
    public static final long UNAVAILABLE = -1L;
    public static final long PREPARING = -2L;
    public static final long UNKNOWN_SIZE = -3L;
    public static final long ACCESS_FAILURE = -4L;
    public static final long LOW_STORAGE_THRESHOLD_BYTES = 50000000;
    public static final String CAMERA_SESSION_SCHEME = "camera_session";

    private static final String GOOGLE_COM = "google.com";
    private static final HashMap<Uri, Uri> sSessionsToContentUris = new HashMap<>();
    private static final HashMap<Uri, Uri> sContentUrisToSessions = new HashMap<>();
    private static final LruCache<Uri, Bitmap> sSessionsToPlaceholderBitmap =
            // 20MB cache as an upper bound for session bitmap storage
            new LruCache<Uri, Bitmap>(20 * 1024 * 1024) {
                @Override
                protected int sizeOf(Uri key, Bitmap value) {
                    return value.getByteCount();
                }
            };
    private static final HashMap<Uri, Point> sSessionsToSizes = new HashMap<>();
    private static final HashMap<Uri, Integer> sSessionsToPlaceholderVersions = new HashMap<>();

    public static String getLogCatDir() {
        return getMediaStoragePath(PATH_LOGCAT);
    }


    @Retention(RetentionPolicy.SOURCE)
    @IntDef({PATH_CONFIG, PATH_VISITOR, PATH_PATCH, PATH_VISITOR_FRONT_DOOR, PATH_VISITOR_LOBBY,
            PATH_SECURITY_WALLPAD, PATH_VIDEO_MEMO, PATH_VOICE_MEMO, PATH_DRAWING_MEMO, PATH_SCREEN_SAVER,
    PATH_LOGCAT})
    public @interface MediaPath {}
    public static final int PATH_CONFIG                    = 0x01;
    public static final int PATH_VISITOR                   = 0x02;
    public static final int PATH_PATCH                     = 0x03;
    public static final int PATH_VISITOR_FRONT_DOOR        = 0x100;
    public static final int PATH_VISITOR_LOBBY             = 0x101;
    public static final int PATH_SECURITY_WALLPAD          = 0x102;
    public static final int PATH_VIDEO_MEMO                = 0x103;
    public static final int PATH_VOICE_MEMO                = 0x104;
    public static final int PATH_DRAWING_MEMO              = 0x105;
    public static final int PATH_SCREEN_SAVER              = 0x106;

    public static final int PATH_LOGCAT                    = 0x200;


    public static boolean hasWriteExternalStoragePermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static void askWriteExternalStoragePermission(Activity activityContext) {
        ActivityCompat.requestPermissions(activityContext,
                new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
    }

    public static String getMediaStoragePath(@MediaPath int type) {
        String path;
        if(hasWriteExternalStoragePermission(LauncherApp.getInstance())) {
            path = Environment.getExternalStorageDirectory().getAbsolutePath();
        } else {
            path = LauncherApp.getInstance().getFilesDir().getAbsolutePath();
        }
        switch(type) {
            case PATH_CONFIG: return path + "/HomeNetwork/config/";
            case PATH_VISITOR: return path + "/HomeNetwork/visitor/";
            case PATH_PATCH: return path + "/HomeNetwork/patch/";
            case PATH_VISITOR_FRONT_DOOR: return path + "/HomeNetwork/visitor/front_door/";
            case PATH_VISITOR_LOBBY: return path + "/HomeNetwork/visitor/lobby/";
            case PATH_SECURITY_WALLPAD: return path + "/HomeNetwork/security/wallpad/";
            case PATH_VIDEO_MEMO:
            case PATH_VOICE_MEMO: return path + "/HomeNetwork/memo/";
            case PATH_DRAWING_MEMO: return path + "/HomeNetwork/memo/drawing/";
            case PATH_SCREEN_SAVER: return path + "/HomeNetwork/screensaver/";
            case PATH_LOGCAT: return path + "/HomeNetwork/logcat/";
        }
        return path;
    }

    public static String getUsbStoragePath(@MediaPath int type) {
        String path = Environment.getExternalStorageDirectory().getAbsolutePath();
        switch(type) {
            case PATH_CONFIG: return path + "/HomeNetwork/config/";
            case PATH_VISITOR: return path + "/HomeNetwork/visitor/";
            case PATH_PATCH: return path + "/HomeNetwork/patch/";
            case PATH_VISITOR_FRONT_DOOR: return path + "/HomeNetwork/visitor/front_door/";
            case PATH_VISITOR_LOBBY: return path + "/HomeNetwork/visitor/lobby/";
            case PATH_SECURITY_WALLPAD: return path + "/HomeNetwork/security/wallpad/";
            case PATH_VIDEO_MEMO:
            case PATH_VOICE_MEMO: return path + "/HomeNetwork/memo/";
            case PATH_DRAWING_MEMO: return path + "/HomeNetwork/memo/drawing/";
            case PATH_SCREEN_SAVER: return path + "/HomeNetwork/screensaver/";
        }
        return path;
    }

    public static int getMediaMax(@MediaPath int type) {
        switch(type) {
            case PATH_VISITOR_FRONT_DOOR:
            case PATH_VISITOR_LOBBY: return 30;
            case PATH_SECURITY_WALLPAD: return 2;
            case PATH_VIDEO_MEMO: return 3;
            case PATH_VOICE_MEMO: return 10;
            case PATH_DRAWING_MEMO: return 20;
        }

        return 10;
    }

    /**
     * Save the image with default JPEG MIME type and add it to the MediaStore.
     *
     * @param resolver The The content resolver to use.
     * @param title The title of the media file.
     * @param date The date for the media file.
     * @param location The location of the media file.
     * @param orientation The orientation of the media file.
     * @param jpeg The JPEG data.
     * @param width The width of the media file after the orientation is
     *              applied.
     * @param height The height of the media file after the orientation is
     *               applied.
     */
    public static String addJpegImage(ContentResolver resolver, String title, long date,
                                  Location location, int orientation, byte[] jpeg, int width,
                                  int height) throws IOException {

        return addImage(resolver, title, date, location, orientation, jpeg, width, height, MIME_TYPE_JPEG);
    }

    /**
     * Saves the media with a given MIME type and adds it to the MediaStore.
     * <p>
     * The path will be automatically generated according to the title.
     * </p>
     *
     * @param resolver The The content resolver to use.
     * @param title The title of the media file.
     * @param data The data to save.
     * @param date The date for the media file.
     * @param location The location of the media file.
     * @param orientation The orientation of the media file.
     * @param width The width of the media file after the orientation is
     *            applied.
     * @param height The height of the media file after the orientation is
     *            applied.
     * @param mimeType The MIME type of the data.
     * @return The URI of the added image, or null if the image could not be
     *         added.
     */
    public static String addImage(ContentResolver resolver, String title, long date,
                                  Location location, int orientation, byte[] data, int width,
                                  int height, String mimeType) throws IOException {

        String path = generateFilepath(title, mimeType);

        long fileLength = writeFile(path, data);
        if (fileLength >= 0) {
            if(addImageToMediaStore(resolver, title, date, location, orientation, fileLength,
                    path, width, height, mimeType) != null) {
                return path;
            }
            return path;
        }
        return null;
    }

    public static String addBitmapImage(ContentResolver resolver, String title, long date, Bitmap bitmap){

        if(bitmap == null)
            return null;

        String path = generateFilepath(title, StorageHelper.MIME_TYPE_JPEG);

        try{

            if (!createDirectoryIfNeeded(path)) {
                Logger.e(TAG, "Failed to create parent directory for file: " + path);
                return null;
            }

            FileOutputStream out = new FileOutputStream(path);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
            out.close();
           if(addImageToMediaStore(resolver, title, date, null, 0, new File(path).length(),
                    path, bitmap.getWidth(), bitmap.getHeight(), StorageHelper.MIME_TYPE_JPEG) != null) {
                return path;
            }
            return path;

        }catch(FileNotFoundException exception){
            Logger.e("FileNotFoundException",
                    exception.getMessage());
        }
        catch(IOException exception){
            Logger.e("IOException", exception.getMessage());
        }
        return null;
    }

    /**
     * Add the entry for the media file to media store.
     *
     * @param resolver The The content resolver to use.
     * @param title The title of the media file.
     * @param date The date for the media file.
     * @param location The location of the media file.
     * @param orientation The orientation of the media file.
     * @param width The width of the media file after the orientation is
     *            applied.
     * @param height The height of the media file after the orientation is
     *            applied.
     * @param mimeType The MIME type of the data.
     * @return The content URI of the inserted media file or null, if the image
     *         could not be added.
     */
    public static Uri addImageToMediaStore(ContentResolver resolver, String title, long date,
                                           Location location, int orientation, long jpegLength, String path, int width, int height,
                                           String mimeType) {
        // Insert into MediaStore.
        ContentValues values =
                getContentValuesForData(title, date, location, orientation, jpegLength, path, width,
                        height, mimeType);

        Uri uri = null;
        try {

            uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        } catch (Throwable th)  {
            // This can happen when the external volume is already mounted, but
            // MediaScanner has not notify MediaProvider to add that volume.
            // The picture is still safe and MediaScanner will find it and
            // insert it into MediaProvider. The only problem is that the user
            // cannot click the thumbnail to review the picture.
            Logger.e(TAG, "Failed to write MediaStore" + th);
        }
        return uri;
    }

    // Get a ContentValues object for the given photo data
    public static ContentValues getContentValuesForData(String title,
                                                        long date, Location location, int orientation, long jpegLength,
                                                        String path, int width, int height, String mimeType) {

        File file = new File(path);
        long dateModifiedSeconds = TimeUnit.MILLISECONDS.toSeconds(file.lastModified());

        ContentValues values = new ContentValues(11);
        values.put(MediaStore.Images.ImageColumns.TITLE, title);
        values.put(MediaStore.Images.ImageColumns.DISPLAY_NAME, title + JPEG_POSTFIX);
        values.put(MediaStore.Images.ImageColumns.DATE_TAKEN, date);
        values.put(MediaStore.Images.ImageColumns.MIME_TYPE, mimeType);
        values.put(MediaStore.Images.ImageColumns.DATE_MODIFIED, dateModifiedSeconds);
        // Clockwise rotation in degrees. 0, 90, 180, or 270.
        values.put(MediaStore.Images.ImageColumns.ORIENTATION, orientation);
        values.put(MediaStore.Images.ImageColumns.DATA, path);
        values.put(MediaStore.Images.ImageColumns.SIZE, jpegLength);

        setImageSize(values, width, height);

        if (location != null) {
            values.put(MediaStore.Images.ImageColumns.LATITUDE, location.getLatitude());
            values.put(MediaStore.Images.ImageColumns.LONGITUDE, location.getLongitude());
        }
        return values;
    }

    /**
     * Add a placeholder for a new image that does not exist yet.
     *
     * @param placeholder the placeholder image
     * @return A new URI used to reference this placeholder
     */
    public static Uri addPlaceholder(Bitmap placeholder) {
        Uri uri = generateUniquePlaceholderUri();
        replacePlaceholder(uri, placeholder);
        return uri;
    }

    /**
     * Remove a placeholder from in memory storage.
     */
    public static void removePlaceholder(Uri uri) {
        sSessionsToSizes.remove(uri);
        sSessionsToPlaceholderBitmap.remove(uri);
        sSessionsToPlaceholderVersions.remove(uri);
    }

    /**
     * Add or replace placeholder for a new image that does not exist yet.
     *
     * @param uri the uri of the placeholder to replace, or null if this is a
     *            new one
     * @param placeholder the placeholder image
     * @return A URI used to reference this placeholder
     */
    public static void replacePlaceholder(Uri uri, Bitmap placeholder) {
        Logger.v(TAG, "session bitmap cache size: " + sSessionsToPlaceholderBitmap.size());
        Point size = new Point(placeholder.getWidth(), placeholder.getHeight());
        sSessionsToSizes.put(uri, size);
        sSessionsToPlaceholderBitmap.put(uri, placeholder);
        Integer currentVersion = sSessionsToPlaceholderVersions.get(uri);
        sSessionsToPlaceholderVersions.put(uri, currentVersion == null ? 0 : currentVersion + 1);
    }

    /**
     * Creates an empty placeholder.
     *
     * @param size the size of the placeholder in pixels.
     * @return A new URI used to reference this placeholder
     */
    @NonNull
    public static Uri addEmptyPlaceholder(@NonNull Size size) {
        Uri uri = generateUniquePlaceholderUri();
        sSessionsToSizes.put(uri, new Point(size.getWidth(), size.getHeight()));
        sSessionsToPlaceholderBitmap.remove(uri);
        Integer currentVersion = sSessionsToPlaceholderVersions.get(uri);
        sSessionsToPlaceholderVersions.put(uri, currentVersion == null ? 0 : currentVersion + 1);
        return uri;
    }

    /**
     * Take jpeg bytes and add them to the media store, either replacing an existing item
     * or a placeholder uri to replace
     * @param imageUri The content uri or session uri of the image being updated
     * @param resolver The content resolver to use
     * @param title of the image
     * @param date of the image
     * @param location of the image
     * @param orientation of the image
     * @param jpeg bytes of the image
     * @param width of the image
     * @param height of the image
     * @param mimeType of the image
     * @return The content uri of the newly inserted or replaced item.
     */
    public static Uri updateImage(Uri imageUri, ContentResolver resolver, String title, long date,
                                  Location location, int orientation,
                                  byte[] jpeg, int width, int height, String mimeType) throws IOException {
        String path = generateFilepath(title, mimeType);
        writeFile(path, jpeg);
        return updateImage(imageUri, resolver, title, date, location, orientation, jpeg.length, path,
                width, height, mimeType);
    }

    private static Uri generateUniquePlaceholderUri() {
        Uri.Builder builder = new Uri.Builder();
        String uuid = UUID.randomUUID().toString();
        builder.scheme(CAMERA_SESSION_SCHEME).authority(GOOGLE_COM).appendPath(uuid);
        return builder.build();
    }

    private static void setImageSize(ContentValues values, int width, int height) {
        // The two fields are available since ICS but got published in JB
        values.put(MediaStore.MediaColumns.WIDTH, width);
        values.put(MediaStore.MediaColumns.HEIGHT, height);
    }

    /**
     * Writes the JPEG data to a file. If there's EXIF info, the EXIF header
     * will be added.
     *
     * @param path The path to the target file.
     * @param jpeg The JPEG data.
     *
     * @return The size of the file. -1 if failed.
     */
    public static long writeFile(String path, byte[] jpeg) {
        if (!createDirectoryIfNeeded(path)) {
            Logger.e(TAG, "Failed to create parent directory for file: " + path);
            return -1;
        }

        FileOutputStream out = null;
        try {
            out = new FileOutputStream(path);
            out.write(jpeg);
            out.flush();
            return jpeg.length;
        } catch (Exception e) {
            Logger.e(TAG, "Failed to write data", e);
        } finally {
            try {
                out.close();
            } catch (Exception e) {
                Logger.e(TAG, "Failed to close file after write", e);
            }
        }
        return -1;
    }

    /**
     * Renames a file.
     *
     * <p/>
     * Can only be used for regular files, not directories.
     *
     * @param inputPath the original path of the file
     * @param newFilePath the new path of the file
     * @return false if rename was not successful
     */
    public static boolean renameFile(File inputPath, File newFilePath) {
        if (newFilePath.exists()) {
            Logger.e(TAG, "File path already exists: " + newFilePath.getAbsolutePath());
            return false;
        }
        if (inputPath.isDirectory()) {
            Logger.e(TAG, "Input path is directory: " + inputPath.getAbsolutePath());
            return false;
        }
        if (!createDirectoryIfNeeded(newFilePath.getAbsolutePath())) {
            Logger.e(TAG, "Failed to create parent directory for file: " +
                    newFilePath.getAbsolutePath());
            return false;
        }
        return inputPath.renameTo(newFilePath);
    }


    /**
     * Given a file path, makes sure the directory it's in exists, and if not
     * that it is created.
     *
     * @param filePath the absolute path of a file, e.g. '/foo/bar/file.jpg'.
     * @return Whether the directory exists. If 'false' is returned, this file
     *         cannot be written to since the parent directory could not be
     *         created.
     */
    public static boolean createDirectoryIfNeeded(String filePath) {
        File currentFile = new File(filePath);
        if(currentFile.isFile()) {
            File parentDir = new File(currentFile.getParent());
            // If the parent exists, return 'true' if it is a directory. If it's a
            // file, return 'false'.
            if (parentDir.exists()) {
                return parentDir.isDirectory();
            }
            // If the parent does not exists, attempt to create it and return
            // whether creating it succeeded.
            return parentDir.mkdirs();
        }
        else if(currentFile.isDirectory()) {
            if(currentFile.exists())
                return true;
            return currentFile.mkdirs();
        }

        return false;
    }

    /** Updates the image values in MediaStore. */
    private static Uri updateImage(Uri imageUri, ContentResolver resolver, String title,
                                   long date, Location location, int orientation, int jpegLength,
                                   String path, int width, int height, String mimeType) {

        ContentValues values =
                getContentValuesForData(title, date, location, orientation, jpegLength, path,
                        width, height, mimeType);

        Uri resultUri = imageUri;
        if (StorageHelper.isSessionUri(imageUri)) {
            // If this is a session uri, then we need to add the image
            resultUri = addImageToMediaStore(resolver, title, date, location, orientation,
                    jpegLength, path, width, height, mimeType);
            sSessionsToContentUris.put(imageUri, resultUri);
            sContentUrisToSessions.put(resultUri, imageUri);
        } else {
            // Update the MediaStore
            resolver.update(imageUri, values, null, null);
        }
        return resultUri;
    }

    public static String generateFilepath(String title, String mimeType) {
        return generateFilepath(DIRECTORY, title, mimeType);
    }

    public static String generateFilepath(String directory, String title, String mimeType) {
        String extension = null;
        if (MIME_TYPE_JPEG.equals(mimeType)) {
            extension = JPEG_POSTFIX;
        } else if (MIME_TYPE_GIF.equals(mimeType)) {
            extension = GIF_POSTFIX;
        } else {
            throw new IllegalArgumentException("Invalid mimeType: " + mimeType);
        }
        return (new File(directory, title + extension)).getAbsolutePath();
    }

    /**
     * @return Whether a placeholder size for the session with the given URI
     *         exists.
     */
    public static boolean containsPlaceholderSize(Uri uri) {
        return sSessionsToSizes.containsKey(uri);
    }

    /**
     * Returns the dimensions of the placeholder image
     *
     * @param uri the session uri to look up
     * @return The size
     */
    public static Point getSizeForSession(Uri uri) {
        return sSessionsToSizes.get(uri);
    }

    /**
     * Takes a session URI and returns the finished image's content URI
     *
     * @param uri the uri of the session that was replaced
     * @return The uri of the new media item, if it exists, or null.
     */
    public static Uri getContentUriForSessionUri(Uri uri) {
        return sSessionsToContentUris.get(uri);
    }

    /**
     * Takes a content URI and returns the original Session Uri if any
     *
     * @param contentUri the uri of the media store content
     * @return The session uri of the original session, if it exists, or null.
     */
    public static Uri getSessionUriFromContentUri(Uri contentUri) {
        return sContentUrisToSessions.get(contentUri);
    }

    /**
     * Determines if a URI points to a camera session
     *
     * @param uri the uri to check
     * @return true if it is a session uri.
     */
    public static boolean isSessionUri(Uri uri) {
        return uri.getScheme().equals(CAMERA_SESSION_SCHEME);
    }

    public static long getAvailableSpace() {
        String state = Environment.getExternalStorageState();
        Logger.d(TAG, "External storage state=" + state);
        if (Environment.MEDIA_CHECKING.equals(state)) {
            return PREPARING;
        }
        if (!Environment.MEDIA_MOUNTED.equals(state)) {
            return UNAVAILABLE;
        }

        File dir = new File(DIRECTORY);
        dir.mkdirs();
        if (!dir.isDirectory() || !dir.canWrite()) {
            return UNAVAILABLE;
        }

        try {
            StatFs stat = new StatFs(DIRECTORY);
            return stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
        } catch (Exception e) {
            Logger.i(TAG, "Fail to access external storage", e);
        }
        return UNKNOWN_SIZE;
    }

    /**
     * OSX requires plugged-in USB storage to have path /DCIM/NNNAAAAA to be
     * imported. This is a temporary fix for bug#1655552.
     */
    public static void ensureOSXCompatible() {
        File nnnAAAAA = new File(DCIM, "100ANDRO");
        if (!(nnnAAAAA.exists() || nnnAAAAA.mkdirs())) {
            Logger.e(TAG, "Failed to create " + nnnAAAAA.getPath());
        }
    }

    public static String getConfigurationPath() {
        return getMediaStoragePath(PATH_CONFIG);
    }

    /**
     * 동작은 정확하게 하지만 되도록 writeConfigToStorage() 를 이용바랍니다.
     */
    @Deprecated
    public static boolean writeContentToPath(String externalPath, String fileName, String content) {
        File root = Environment.getExternalStorageDirectory();
        File dir = new File (root.getAbsolutePath() + "/" + externalPath + "/");
        dir.mkdir();
        File file = new File(dir, fileName);
        try {
            FileWriter fileWriter = new FileWriter(file);
            BufferedWriter bufferedWriter = new BufferedWriter(fileWriter);
            bufferedWriter.write(content);
            bufferedWriter.flush();
            bufferedWriter.close();
            return true;
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            Logger.w(TAG, "******* File not found. Did you" +
                    " add a WRITE_EXTERNAL_STORAGE permission to the   manifest?");
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * 동작은 정확하게 하지만 되도록 readConfigFromStorage() 를 이용바랍니다.
     */
    @Deprecated
    public static String readContentFromPath(String externalPath, String fileName) {
        StringBuilder stringBuilder = new StringBuilder();
        File root = Environment.getExternalStorageDirectory();
        File file = new File(root.getAbsolutePath() + "/" + externalPath + "/" + fileName);
        try {
            FileReader fileReader = new FileReader(file);
            BufferedReader bufferedReader = new BufferedReader(fileReader);
            String line;
            while ((line = bufferedReader.readLine()) != null){
                stringBuilder.append(line);
            }
            bufferedReader.close();
        } catch (IOException e) {
            Logger.e(TAG, "IOException", e);
        }

        return stringBuilder.toString();
    }

    public static boolean writeConfigToStorage(String fileName, String content) {
        File dir = new File(getMediaStoragePath(PATH_CONFIG));
        dir.mkdirs();
        if(dir.exists()) {
            File [] files = dir.listFiles();
            if(files != null) {
                for(File file : files) {
                    try {
                        if(file.isFile() && file.getName().equals(fileName)){
                            file.delete();
                            Logger.w(TAG, fileName + " has been deleted");
                        }
                    }
                    catch(Exception e) {
                        Logger.e(TAG, "Failed to delete file: " + fileName, e);
                    }
                }
            }
        }
        File file = new File(dir, fileName);
        try {
            FileWriter fileWriter = new FileWriter(file);
            BufferedWriter bufferedWriter = new BufferedWriter(fileWriter);
            bufferedWriter.write(content);
            bufferedWriter.flush();
            bufferedWriter.close();
            Logger.w(TAG, fileName + " saved!");
            return true;
        } catch (FileNotFoundException e) {
            Logger.w(TAG, "******* File not found. Did you" +
                    " add a WRITE_EXTERNAL_STORAGE permission to the   manifest?");
        } catch (IOException e) {
            Logger.e(TAG, "IOException", e);
        }
        return false;
    }
    public static void readAllConfigFiles() {
        File dir = new File(getMediaStoragePath(PATH_CONFIG));

        StorageHelper.getMediaStoragePath(StorageHelper.PATH_CONFIG);

        if(dir.exists()) {
            File [] files = dir.listFiles();
            if(files != null) {
                for(File file : files) {
                    try {
                        JSONObject jsonObject = new JSONObject(readConfigFromStorage_file(file));
                        String fileName = file.getName();
                        fileName = fileName.substring(0, fileName.lastIndexOf("."));
                        Logger.d(TAG, "fileName: " + fileName);
                        assert RestFulApiRequestHelper.getInstance() != null;
                        RestFulApiRequestHelper.getInstance().parseRtcServerResponseInfo(jsonObject, fileName);
                    }
                    catch(Exception e) {
                        Logger.e(TAG, "Failed to read file: " + e.getMessage(), e);
                    }
                }
            }
        }
    }
    public static String readConfigFromStorage_file(File file) {
        StringBuilder stringBuilder = new StringBuilder();
        //File root = Environment.getExternalStorageDirectory();

        if(!file.exists()) return "";
        try {
            FileReader fileReader = new FileReader(file);
            BufferedReader bufferedReader = new BufferedReader(fileReader);
            String line;
            while ((line = bufferedReader.readLine()) != null){
                stringBuilder.append(line);
            }
            bufferedReader.close();
            return stringBuilder.toString();
        } catch (IOException e) {
            Logger.e(TAG, "IOException", e);
        }
        return "";
    }

    public static String readConfigFromStorage(String fileName) {
        StringBuilder stringBuilder = new StringBuilder();
        //File root = Environment.getExternalStorageDirectory();
        File file = new File(getMediaStoragePath(PATH_CONFIG) + fileName);
        if(!file.exists()) return "";
        try {
            FileReader fileReader = new FileReader(file);
            BufferedReader bufferedReader = new BufferedReader(fileReader);
            String line;
            while ((line = bufferedReader.readLine()) != null){
                stringBuilder.append(line);
            }
            bufferedReader.close();
            return stringBuilder.toString();
        } catch (IOException e) {
            Logger.e(TAG, "IOException", e);
        }
        return "";
    }

    public static String readRawFile(Context context, @RawRes int resId) {
        String content = "";
        try {
            Resources res = context.getResources();
            InputStream fin = res.openRawResource(resId);

            StringBuilder stringBuilder = new StringBuilder();
            byte[] b = new byte[fin.available()];
            while (fin.read(b) != -1) {
                stringBuilder.append(new String(b));
            }
            content = stringBuilder.toString();
        }
        catch (Exception e) {
            Logger.e(TAG, "IOException", e);
        }

        return content;
    }

    public static void sync() {
        try {
            Runtime.getRuntime().exec("sync").waitFor();
        } catch (InterruptedException | IOException e) {
            throw new RuntimeException(e);
        }
    }
}
