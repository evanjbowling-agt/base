# Change Log
All notable changes to this project will be documented in this file. This change log follows the conventions of [keepachangelog.com](http://keepachangelog.com/).

## [Upcoming] ;; 1.0.0
### Changed
- Changed `to-base` to return a sequence instead of a formatted string. The sequence returned is `[integer prefix repetend]`, a vector of three lazy seqs of big-endian digits. Sequences can be computed for a much larger range of input values and bases whereas formatted strings require a value-to-character mapping.
- Repeating expansions are detected exactly: the prefix length comes from gcds with the base, and the repetend ends when long division's remainder returns to its start, so even astronomically long repetends can be consumed lazily.
- Digit generation costs a constant number of bigint operations per digit for any base, including bases beyond `Long/MAX_VALUE` (previously O(base) per integer digit).
- `to-base` throws `ex-info` for negative `x` and for a base that is not an integer >= 2.
### Added
- `from-base`, the exact inverse of `to-base`.
### Removed
- Removed `hex-to-base64url`, `uuid-to-base64url` and other convenience functions.
- Removed `to-base-seq`; `to-base` returns the sequence form.
- Removed string formatting and its options map.
- Removed the `org.clojure/math.numeric-tower` dependency.

## [Unreleased] ;; 0.1.2
### Fixed
- #1 Support for rationals that cannot be coerced to BigDecimal (e.g. 1/3, 1/7, 1/9).
### Deprecated
- `hex-to-base64url`, `uuid-to-base64url` and other convenience functions.

## [0.1.1] - 2019-04-13
### Added
- Add `hex-to-base64url`, `uuid-to-base64url` and other convenience functions. 

## [0.1.0] - 2019-03-03
### Added
- Initial release.
- Add `to-base` and `to-base-seq` functions.


[Unreleased] https://github.com/evanjbowling/base/compare/0.1.0...HEAD
