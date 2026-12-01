package com.example.healthrecorder.book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * 读后感明细：一本书可有多条，每条对应一个页面区间。
 * 与 BookRecord.notes（整本书的读后感）并存，互不影响。
 */
public class BookNote {
    private int id;
    private int bookId;
    private int startPage;
    private int endPage;
    private String content;
    private Date createdAt;
    private int userId = 1;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }
    public int getStartPage() { return startPage; }
    public void setStartPage(int startPage) { this.startPage = startPage; }
    public int getEndPage() { return endPage; }
    public void setEndPage(int endPage) { this.endPage = endPage; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    /**
     * 阅读完成时，把过程中的分段读后感按页码顺序拼成一篇完整读后感。
     * 未标页码的笔记排在最后；整本读后感作为「全书总结」放在末尾。
     */
    public static String composeFullReview(String title, String overall, List<BookNote> notes) {
        List<BookNote> sorted = new ArrayList<>();
        if (notes != null) {
            for (BookNote n : notes) {
                if (n != null && n.getContent() != null && !n.getContent().trim().isEmpty()) {
                    sorted.add(n);
                }
            }
        }
        Collections.sort(sorted, new Comparator<BookNote>() {
            @Override
            public int compare(BookNote a, BookNote b) {
                int pa = a.getStartPage() > 0 ? a.getStartPage()
                        : (a.getEndPage() > 0 ? a.getEndPage() : Integer.MAX_VALUE);
                int pb = b.getStartPage() > 0 ? b.getStartPage()
                        : (b.getEndPage() > 0 ? b.getEndPage() : Integer.MAX_VALUE);
                if (pa != pb) return pa < pb ? -1 : 1;
                Date da = a.getCreatedAt() == null ? new Date(0) : a.getCreatedAt();
                Date db = b.getCreatedAt() == null ? new Date(0) : b.getCreatedAt();
                return da.compareTo(db);
            }
        });

        StringBuilder sb = new StringBuilder();
        boolean hasOverall = overall != null && !overall.trim().isEmpty();
        if (title != null && !title.trim().isEmpty() && (!sorted.isEmpty() || hasOverall)) {
            sb.append("《").append(title.trim()).append("》读后感");
        }
        for (BookNote n : sorted) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("【").append(n.getRangeText()).append("】\n").append(n.getContent().trim());
        }
        if (hasOverall) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("【全书总结】\n").append(overall.trim());
        }
        return sb.toString();
    }

    /** 页面区间展示文本，如 "P12-30"；只填一页时显示 "P12" */
    public String getRangeText() {
        if (startPage > 0 && endPage > 0 && endPage != startPage) {
            return "P" + startPage + "-" + endPage;
        }
        if (startPage > 0) return "P" + startPage;
        if (endPage > 0) return "P" + endPage;
        return "未标注页码";
    }
}
