import 'dart:convert';

import 'package:http/http.dart' as http;

/// A loyalty card of the logged-in customer.
class MyCard {
  /// Creates a card.
  const MyCard({
    required this.id,
    required this.number,
    required this.issuedAt,
    required this.stampCapacity,
    this.stamps = 0,
  });

  /// Reads a card from `GET /api/cards/me`.
  factory MyCard.fromJson(Map<String, dynamic> json) => MyCard(
    id: json['id'] as String,
    number: json['number'] as int,
    issuedAt: DateTime.parse(json['issuedAt'] as String),
    stampCapacity: json['stampCapacity'] as int,
    stamps: json['stamps'] as int? ?? 0,
  );

  /// Card id.
  final String id;

  /// Sequential number, shown zero-padded as `#00042`.
  final int number;

  /// When the store issued it.
  final DateTime issuedAt;

  /// Stamps that fill the card; one slot is drawn for each.
  final int stampCapacity;

  /// Stamps on the card, in hundredths of a stamp (`770` is 7,7 stamps).
  final int stamps;
}

/// Thrown by [CardsApi] when the cards cannot be loaded.
class CardsException implements Exception {
  /// Creates the exception; [unauthorized] tells an expired session from an unreachable API.
  const CardsException({required this.unauthorized});

  /// Whether the session is no longer valid.
  final bool unauthorized;

  @override
  String toString() => 'CardsException(unauthorized: $unauthorized)';
}

/// Calls the API's `/api/cards` endpoints.
class CardsApi {
  /// Creates a client for the API at [baseUrl].
  CardsApi({required this.baseUrl, http.Client? httpClient}) : _http = httpClient ?? http.Client();

  /// Requests taking longer than this fail as unavailable.
  static const timeout = Duration(seconds: 10);

  /// Base URL of the API.
  final String baseUrl;

  final http.Client _http;

  /// Lists the cards of the account behind [accessToken], newest first.
  Future<List<MyCard>> myCards(String accessToken) async {
    final http.Response response;
    try {
      response = await _http
          .get(Uri.parse('$baseUrl/api/cards/me'), headers: {'Authorization': 'Bearer $accessToken'})
          .timeout(timeout);
    } on Exception {
      throw const CardsException(unauthorized: false);
    }
    if (response.statusCode != 200) {
      throw CardsException(unauthorized: response.statusCode == 401);
    }
    final cards = jsonDecode(response.body) as List<dynamic>;
    return [for (final card in cards) MyCard.fromJson(card as Map<String, dynamic>)];
  }
}
