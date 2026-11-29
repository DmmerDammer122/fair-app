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
@Table(name = "fair_contacts")
public class FairContact {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fair_id", nullable = false)
	private Fair fair;

	@Column(name = "contact_name", nullable = false, length = 100)
	private String contactName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ContactRole role;

	/** Stored as +91XXXXXXXXXX. */
	@Column(nullable = false, length = 13)
	private String phone;

	@Column(name = "is_whatsapp", nullable = false)
	private boolean whatsapp;

	@Column(name = "is_primary", nullable = false)
	private boolean primary;

	protected FairContact() {
	}

	public FairContact(Fair fair, String contactName, ContactRole role, String phone, boolean whatsapp, boolean primary) {
		this.fair = fair;
		this.contactName = contactName;
		this.role = role;
		this.phone = phone;
		this.whatsapp = whatsapp;
		this.primary = primary;
	}

	public Long getId() { return id; }
	public Fair getFair() { return fair; }
	public String getContactName() { return contactName; }
	public ContactRole getRole() { return role; }
	public String getPhone() { return phone; }
	public boolean isWhatsapp() { return whatsapp; }
	public boolean isPrimary() { return primary; }
}
