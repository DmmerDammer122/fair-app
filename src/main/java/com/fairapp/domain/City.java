package com.fairapp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cities")
public class City {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, length = 80)
	private String name;

	@Column(nullable = false, length = 60)
	private String state;

	@Column(nullable = false, unique = true, length = 80)
	private String slug;

	@Column(name = "is_active", nullable = false)
	private boolean active;

	@Column(name = "hero_image_url", columnDefinition = "text")
	private String heroImageUrl;

	@Column(name = "hero_image_alt", length = 200)
	private String heroImageAlt;

	@Column(name = "hero_image_credit", length = 300)
	private String heroImageCredit;

	@Column(name = "hero_image_source", columnDefinition = "text")
	private String heroImageSource;

	@Column(length = 60)
	private String nickname;

	@Column(name = "theme_background", length = 7)
	private String themeBackground;

	@Column(name = "theme_accent", length = 7)
	private String themeAccent;

	@Column(name = "theme_accent_soft", length = 7)
	private String themeAccentSoft;

	protected City() {
	}

	public String getNickname() { return nickname; }
	public String getThemeBackground() { return themeBackground; }
	public String getThemeAccent() { return themeAccent; }
	public String getThemeAccentSoft() { return themeAccentSoft; }
	public String getHeroImageUrl() { return heroImageUrl; }
	public String getHeroImageAlt() { return heroImageAlt; }
	public String getHeroImageCredit() { return heroImageCredit; }
	public String getHeroImageSource() { return heroImageSource; }

	public Integer getId() { return id; }
	public String getName() { return name; }
	public String getState() { return state; }
	public String getSlug() { return slug; }
	public boolean isActive() { return active; }
}
