package io.github.kyuhayi.batchjob.classifier;

/** What a classifier returns for one ticket. Also the JSON shape the LLM is asked to produce. */
public record Classification(Category category, Sentiment sentiment, String summary) {
}
