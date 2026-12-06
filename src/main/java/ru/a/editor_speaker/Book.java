package ru.a.editor_speaker;

public class Book {
    public long mdate;
    public String mname;
    public int mshift;
    public int mpos;

    public Book(long date, String name, int shift, int pos) {
        mdate=date; mname=name; mshift=shift;; mpos=pos;
    }

    public String getn() { return mname; }
    public int getshift() { return mshift; }
    public int getpos() { return mpos; }
}
