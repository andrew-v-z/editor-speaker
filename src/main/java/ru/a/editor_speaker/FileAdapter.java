package ru.a.editor_speaker;

import android.content.Context;
import android.content.res.TypedArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.io.File;
import java.util.List;

// FileAdapter class
public class FileAdapter extends BaseAdapter {

    private final static String ROOT = "/";

    private final static String IMAGE = "image";
    private final static String AUDIO = "audio";
    private final static String VIDEO = "video";

    private final static String APPLICATION = "application";

    private final LayoutInflater inflater;
    private final List<File> files;

    private int fileId;
    private int audioId;
    private int imageId;
    private int videoId;
    private int folderId;
    private int parentId;
    private int applicationId;

    // Constructor
    public FileAdapter(Context context, List<File> files) {
        inflater = LayoutInflater.from(context);
        this.files = files;

        final TypedArray typedArray =
            context.obtainStyledAttributes(R.styleable.Editor);

        if (typedArray.hasValue(R.styleable.Editor_folder))
            folderId =
                typedArray.getResourceId(R.styleable.Editor_folder, 0);

        if (typedArray.hasValue(R.styleable.Editor_parent))
            parentId =
                typedArray.getResourceId(R.styleable.Editor_parent, 0);

        if (typedArray.hasValue(R.styleable.Editor_file))
            fileId =
                typedArray.getResourceId(R.styleable.Editor_file, 0);

        if (typedArray.hasValue(R.styleable.Editor_audio))
            audioId =
                typedArray.getResourceId(R.styleable.Editor_audio, 0);

        if (typedArray.hasValue(R.styleable.Editor_image))
            imageId =
                typedArray.getResourceId(R.styleable.Editor_image, 0);

        if (typedArray.hasValue(R.styleable.Editor_video))
            videoId =
                typedArray.getResourceId(R.styleable.Editor_video, 0);

        if (typedArray.hasValue(R.styleable.Editor_application))
            applicationId =
                typedArray.getResourceId(R.styleable.Editor_application, 0);

        typedArray.recycle();
    }

    @Override
    public int getCount()
    {
        return files.size();
    }

    @Override
    public Object getItem(int position)
    {
        return null;
    }

    @Override
    public long getItemId(int position)
    {
        return position;
    }

    // Create a new View for each item referenced by the adapter
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        // Create a new view
        if (convertView == null)
            convertView = inflater.inflate(R.layout.file, parent, false);

        // Find the views
        TextView name_title = convertView.findViewById(R.id.name_title);
        File file = files.get(position);

        if (name_title != null) {
            if (file.getParentFile() == null)
                name_title.setText(ROOT);
            else
                name_title.setText(file.getName());

            name_title.setEnabled(true);
            name_title.setClickable(false);

            if (file.isDirectory()) {
                if (position == 0)
                    name_title.setCompoundDrawablesWithIntrinsicBounds(parentId,0, 0, 0);
                else
                    name_title.setCompoundDrawablesWithIntrinsicBounds(folderId,0, 0, 0);
            } else {
                // Get the mime type
                String type = FileUtils.getMimeType(file);
                if (type != null && type.startsWith(IMAGE)) {
                    name_title.setEnabled(false);
                    name_title.setClickable(true);
                    name_title.setCompoundDrawablesWithIntrinsicBounds(imageId,0, 0, 0);
                } else if (type != null && type.startsWith(AUDIO)) {
                    name_title.setEnabled(false);
                    name_title.setClickable(true);
                    name_title.setCompoundDrawablesWithIntrinsicBounds(audioId,0, 0, 0);
                } else if (type != null && type.startsWith(VIDEO)) {
                    name_title.setEnabled(false);
                    name_title.setClickable(true);
                    name_title.setCompoundDrawablesWithIntrinsicBounds(videoId,0, 0, 0);
                } else if (type != null && type.startsWith(APPLICATION))
                    name_title.setCompoundDrawablesWithIntrinsicBounds(applicationId,0, 0, 0);
                else
                    name_title.setCompoundDrawablesWithIntrinsicBounds(fileId,0, 0, 0);
            }

            // Too large
            if (file.length() > Settings.TOO_LARGE)  {
                name_title.setEnabled(false);
                name_title.setClickable(true);
            }
        }

        return convertView;
    }
}
