package com.caliyeti.catanboardanalyzer.model;

/**
 * Supported maritime trade ratios and resource specialties for Catan harbors.
 */
public enum HarborType {
    /** Generic 3:1 maritime trade harbor accepting any single resource type. */
    GENERIC,
    /** Specialized 2:1 lumber (wood) harbor. */
    WOOD,
    /** Specialized 2:1 wool (sheep) harbor. */
    SHEEP,
    /** Specialized 2:1 grain (wheat) harbor. */
    WHEAT,
    /** Specialized 2:1 brick harbor. */
    BRICK,
    /** Specialized 2:1 ore harbor. */
    ORE
}
