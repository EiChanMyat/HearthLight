package com.relief.donation;

/**
 * A donation is only a promise. OFFERED: a donor says they will give. CONFIRMED: a coordinator checked it is real (for example by
 * phone). REJECTED: it looked fake or could not go ahead. RECEIVED: the goods arrived. NOT_RECEIVED: it was confirmed but never
 * came. Only RECEIVED donations count as stock.
 */
public enum DonationStatus { OFFERED, CONFIRMED, REJECTED, RECEIVED, NOT_RECEIVED }
