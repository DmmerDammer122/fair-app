package com.fairapp.domain;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "organizers")
public class Organizer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(name = "org_name", length = 150)
	private String orgName;

	@Column(unique = true)
	private String email; // optional

	@Column(nullable = false, length = 13)
	private String phone;

	@Column(name = "password_hash")
	private String passwordHash;

	@Column(length = 100)
	private String instagram;

	@Column(name = "created_at", nullable = false, insertable = false, updatable = false)
	private OffsetDateTime createdAt;

	protected Organizer() {
	}

	/** An organiser added by an admin; no login yet. */
	public Organizer(String name, String orgName, String email, String phone, String instagram) {
		this.name = name;
		this.orgName = orgName;
		this.email = email;
		this.phone = phone;
		this.instagram = instagram;
	}

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getOrgName() { return orgName; }
	public String getEmail() { return email; }
	public String getPhone() { return phone; }
	public String getPasswordHash() { return passwordHash; }
	public String getInstagram() { return instagram; }
	public OffsetDateTime getCreatedAt() { return createdAt; }
}
