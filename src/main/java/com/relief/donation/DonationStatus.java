package com.relief.donation;

/** A donation is only a promise until a coordinator confirms the goods arrived. Only RECEIVED donations count as stock. */
public enum DonationStatus { OFFERED, RECEIVED, NOT_RECEIVED }
