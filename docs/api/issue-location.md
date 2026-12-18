# Civic issue location

Issue creation accepts an optional `location` object containing latitude, longitude, a human-readable address, and an optional landmark.

Coordinates are validated against geographic bounds (latitude -90 to 90, longitude -180 to 180) and stored to six decimal places. The database also enforces the coordinate ranges and one location record per issue.

Location is optional so citizens can still submit a report when device location is unavailable. When supplied, the location summary is returned with issue creation and issue history responses.
