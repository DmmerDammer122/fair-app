package com.fairapp.domain;

import java.math.BigDecimal;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "venues")
public class Venue {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "area_id", nullable = false)
	private Area area;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(name = "address_line", nullable = false, length = 250)
	private String addressLine;

	@Column(length = 150)
	private String landmark;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(nullable = false, length = 6)
	private String pincode;

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal latitude;

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal longitude;

	@Column(name = "google_maps_url", columnDefinition = "text")
	private String googleMapsUrl;

	protected Venue() {
	}

	public Venue(Area area, String name, String addressLine, String landmark, String pincode, BigDecimal latitude,
			BigDecimal longitude, String googleMapsUrl) {
		this.area = area;
		this.name = name;
		this.addressLine = addressLine;
		this.landmark = landmark;
		this.pincode = pincode;
		this.latitude = latitude;
		this.longitude = longitude;
		this.googleMapsUrl = googleMapsUrl;
	}

	public Long getId() { return id; }
	public Area getArea() { return area; }
	public String getName() { return name; }
	public String getAddressLine() { return addressLine; }
	public String getLandmark() { return landmark; }
	public String getPincode() { return pincode; }
	public BigDecimal getLatitude() { return latitude; }
	public BigDecimal getLongitude() { return longitude; }
	public String getGoogleMapsUrl() { return googleMapsUrl; }
}
