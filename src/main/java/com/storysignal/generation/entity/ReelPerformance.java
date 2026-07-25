package com.storysignal.generation.entity;

import com.storysignal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A manually-recorded performance snapshot for a reel, after it's been posted. Never overwritten
 * — each check-in (e.g. 1-hour, 24-hour) is its own row, so history is preserved. There is no
 * automatic pull from Instagram here: that would need a Meta developer app, OAuth consent, and a
 * linked business account the user would have to set up themselves.
 */
@Entity
@Table(name = "reel_performance")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReelPerformance extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reel_package_id", nullable = false)
    private ReelPackage reelPackage;

    @Column
    private Integer views;

    @Column
    private Integer likes;

    @Column
    private Integer comments;

    @Column
    private Integer saves;

    @Column
    private Integer shares;

    public ReelPerformance(ReelPackage reelPackage, Integer views, Integer likes, Integer comments,
                            Integer saves, Integer shares) {
        this.reelPackage = reelPackage;
        this.views = views;
        this.likes = likes;
        this.comments = comments;
        this.saves = saves;
        this.shares = shares;
    }
}
