package com.fairapp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "fair_categories")
public class FairCategory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Short id;

	@Column(nullable = false, unique = true, length = 60)
	private String name;

	@Column(nullable = false, unique = true, length = 60)
	private String slug;

	@Column(name = "sort_order", nullable = false)
	private short sortOrder;

	protected FairCategory() {
	}

	public Short getId() { return id; }
	public String getName() { return name; }
	public String getSlug() { return slug; }
	public short getSortOrder() { return sortOrder; }
}
