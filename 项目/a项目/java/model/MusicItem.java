package com.cdcas.textbook.model;

public class MusicItem {
    private String title;
    private String artist;
    private String url;
    private String pic;
    private String lrc;

    public MusicItem() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getPic() { return pic; }
    public void setPic(String pic) { this.pic = pic; }

    public String getLrc() { return lrc; }
    public void setLrc(String lrc) { this.lrc = lrc; }
}
