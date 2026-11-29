package com.fairapp.domain;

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
@Table(name = "stall_types")
public class StallType {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fair_id", nullable = false)
	private Fair fair;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 30)
	private String size;

	@Column(name = "price_paise", nullable = false)
	private int pricePaise;

	@Column(name = "total_stalls", nullable = false)
	private int totalStalls;

	@Column(name = "stalls_available", nullable = false)
	private int stallsAvailable;

	@Column(length = 250)
	private String includes;

	protected StallType() {
	}

	public StallType(Fair fair, String name, String size, int pricePaise, int totalStalls, int stallsAvailable,
			String includes) {
		this.fair = fair;
		this.name = name;
		this.size = size;
		this.pricePaise = pricePaise;
		this.totalStalls = totalStalls;
		this.stallsAvailable = stallsAvailable;
		this.includes = includes;
	}

	public Long getId() { return id; }
	public Fair getFair() { return fair; }
	public String getName() { return name; }
	public String getSize() { return size; }
	public int getPricePaise() { return pricePaise; }
	public int getTotalStalls() { return totalStalls; }
	public int getStallsAvailable() { return stallsAvailable; }
	public String getIncludes() { return includes; }
}
