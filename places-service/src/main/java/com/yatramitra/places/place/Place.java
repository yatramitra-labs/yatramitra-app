package com.yatramitra.places.place;

import com.yatramitra.places.city.City;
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
import java.math.BigDecimal;
import java.time.LocalTime;

@Entity
@Table(name = "place")
public class Place {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "city_code")
    private City city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlaceKind kind;

    private String category;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(name = "suitable_for")
    private String suitableFor;

    private BigDecimal rating;

    @Column(name = "price_min")
    private Integer priceMin;

    @Column(name = "price_max")
    private Integer priceMax;

    private String tier;

    @Column(name = "visit_minutes")
    private Integer visitMinutes;

    @Column(name = "open_time")
    private LocalTime openTime;

    @Column(name = "close_time")
    private LocalTime closeTime;

    @Column(name = "veg_only")
    private boolean vegOnly;

    @Column(name = "open_24x7")
    private boolean open24x7;

    private String amenities;

    @Column(name = "sample_data")
    private boolean sampleData;

    protected Place() {
    }

    public Long getId() { return id; }
    public City getCity() { return city; }
    public PlaceKind getKind() { return kind; }
    public String getCategory() { return category; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getSuitableFor() { return suitableFor; }
    public BigDecimal getRating() { return rating; }
    public Integer getPriceMin() { return priceMin; }
    public Integer getPriceMax() { return priceMax; }
    public String getTier() { return tier; }
    public Integer getVisitMinutes() { return visitMinutes; }
    public LocalTime getOpenTime() { return openTime; }
    public LocalTime getCloseTime() { return closeTime; }
    public boolean isVegOnly() { return vegOnly; }
    public boolean isOpen24x7() { return open24x7; }
    public String getAmenities() { return amenities; }
    public boolean isSampleData() { return sampleData; }
}
