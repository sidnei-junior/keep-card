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
    this.redeemed = 0,
  });

  /// Reads a card from `GET /api/cards/me`.
  factory MyCard.fromJson(Map<String, dynamic> json) => MyCard(
    id: json['id'] as String,
    number: json['number'] as int,
    issuedAt: DateTime.parse(json['issuedAt'] as String),
    stampCapacity: json['stampCapacity'] as int,
    stamps: json['stamps'] as int? ?? 0,
    redeemed: json['redeemed'] as int? ?? 0,
  );

  /// Card id.
  final String id;

  /// Sequential number, shown zero-padded as `#00042`.
  final int number;

  /// When the store issued it.
  final DateTime issuedAt;

  /// Stamps that fill the card; one slot is drawn for each.
  final int stampCapacity;

  /// Stamps on the card, always whole, in hundredths (`700` is 7 stamps).
  final int stamps;

  /// Stamps of this card already spent on rewards, in hundredths; the oldest cards are spent first.
  final int redeemed;
}

/// A reward the customer can ask for at the store.
class Reward {
  /// Creates a reward.
  const Reward({required this.productId, required this.name, required this.cost, required this.missing});

  /// Reads a reward from `GET /api/rewards/me`.
  factory Reward.fromJson(Map<String, dynamic> json) => Reward(
    productId: json['productId'] as String,
    name: json['name'] as String,
    cost: json['cost'] as int,
    missing: json['missing'] as int,
  );

  /// The reward product.
  final String productId;

  /// Product name.
  final String name;

  /// Stamps it costs, in hundredths.
  final int cost;

  /// Stamps still missing, in hundredths; zero when the customer can take it now.
  final int missing;

  /// Whether the customer has enough stamps for it.
  bool get affordable => missing == 0;
}

/// The stamps the customer can spend and the store's rewards.
class MyRewards {
  /// Creates the rewards.
  const MyRewards({required this.available, required this.rewards});

  /// Reads the body of `GET /api/rewards/me`.
  factory MyRewards.fromJson(Map<String, dynamic> json) => MyRewards(
    available: json['available'] as int,
    rewards: [for (final reward in json['rewards'] as List<dynamic>) Reward.fromJson(reward as Map<String, dynamic>)],
  );

  /// Stamps not spent yet across all the customer's cards, in hundredths.
  final int available;

  /// Active rewards, cheapest first.
  final List<Reward> rewards;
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

/// Calls the API's `/api/cards` and `/api/rewards` endpoints.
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
    final cards = await _get('/api/cards/me', accessToken) as List<dynamic>;
    return [for (final card in cards) MyCard.fromJson(card as Map<String, dynamic>)];
  }

  /// Lists the rewards with the stamps the account behind [accessToken] can spend.
  Future<MyRewards> myRewards(String accessToken) async =>
      MyRewards.fromJson(await _get('/api/rewards/me', accessToken) as Map<String, dynamic>);

  Future<Object?> _get(String path, String accessToken) async {
    final http.Response response;
    try {
      response = await _http
          .get(Uri.parse('$baseUrl$path'), headers: {'Authorization': 'Bearer $accessToken'})
          .timeout(timeout);
    } on Exception {
      throw const CardsException(unauthorized: false);
    }
    if (response.statusCode != 200) {
      throw CardsException(unauthorized: response.statusCode == 401);
    }
    return jsonDecode(response.body);
  }
}
