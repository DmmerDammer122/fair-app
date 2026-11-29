package com.fairapp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "fair_images")
public class FairImage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fair_id", nullable = false)
	private Fair fair;

	@Enumerated(EnumType.STRING)
	@Column(name = "image_type", nullable = false, length = 12)
	private ImageType imageType;

	@Column(nullable = false, columnDefinition = "text")
	private String url;

	@Column(name = "thumbnail_url", columnDefinition = "text")
	private String thumbnailUrl;

	@Column(name = "sort_order", nullable = false)
	private short sortOrder;

	protected FairImage() {
	}

	public FairImage(Fair fair, ImageType imageType, String url, String thumbnailUrl, short sortOrder) {
		this.fair = fair;
		this.imageType = imageType;
		this.url = url;
		this.thumbnailUrl = thumbnailUrl;
		this.sortOrder = sortOrder;
	}

	public Long getId() { return id; }
	public Fair getFair() { return fair; }
	public ImageType getImageType() { return imageType; }
	public String getUrl() { return url; }
	public String getThumbnailUrl() { return thumbnailUrl; }
	public short getSortOrder() { return sortOrder; }
}
