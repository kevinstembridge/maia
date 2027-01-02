# Styling the dashboards

The dashboards of Maia's libraries follow the same Styling contract as generated components: they carry `maia-*`
classes, and the application owns their appearance. Read [Styling the UI](ui-styling.md) first, for the cascade layer,
resets and Tailwind. The reasoning is in
[ADR 0021](adr/0021-generated-ui-carries-classes-and-the-application-owns-styling.md).


## Each dashboard needs its stylesheet

The layout of a dashboard is in the Default stylesheet of its library. **Without it, a dashboard looks broken, not
merely plain.** Include the one of each library that the application uses, in the global stylesheet:

```scss
@use '@maia/maia-ui/styles/defaults';
@use '@maia/maia-elasticsearch/styles/elasticsearch';
@use '@maia/maia-jobs/styles/jobs';
@use '@maia/maia-props/styles/props';
@use '@maia/maia-toggles/styles/toggles';
```

Any ordinary, unlayered rule of the application overrides them, without `!important`.


## Status colours

Each status has one colour, in a variable that all the dashboards share. An application changes it in one place:

```css
:root {
  --maia-status-running: rebeccapurple;
}
```

| Variable | Default | Status |
|---|---|---|
| `--maia-status-running` | `#1976d2` | Running now |
| `--maia-status-success` | `#4caf50` | Finished without a problem |
| `--maia-status-failed` | `#d32f2f` | Failed |
| `--maia-status-idle` | `#9e9e9e` | Neither running nor recently failed |
| `--maia-status-abandoned` | `#9e9e9e` | Marked as abandoned by a User |
| `--maia-status-enabled` | `#4caf50` | Switched on |
| `--maia-status-disabled` | `#9e9e9e` | Switched off |
| `--maia-status-overdue` | `#d32f2f` | Past its review date |
| `--maia-status-overridden` | `#1976d2` | A property with a value that replaces the one of the environment |
| `--maia-status-redundant` | `#fbc02d` | A property whose override has the same value as the environment |
| `--maia-status-default` | `#9e9e9e` | A property without an override |
| `--maia-status-green` | `#4caf50` | An index whose health is green in Elasticsearch |
| `--maia-status-yellow` | `#fbc02d` | An index whose health is yellow |
| `--maia-status-red` | `#d32f2f` | An index whose health is red |
| `--maia-status-not-created` | `#9e9e9e` | An index that the application defines, but that does not exist yet |

The jobs dashboard used to have two blues for running, and both grey and green for idle. Running is now the darker blue,
which stands out better on a light background. Idle is grey, because green means success in the job history.

The toggles dashboard used to have green tiles but blue cards and badges for enabled, and different greys and reds for
the other two. Enabled is now green everywhere, and all three have the shades of the jobs dashboard.

The props dashboard used to have the colours of the Material theme on its cards, and fixed ones on its tiles. The cards now
have those of the tiles.

An element with a status has the class `maia-status--<status>`, e.g. `maia-status--failed`. Inside it, the variable
`--maia-status-color` is the colour of that status. This gives the card of a failed job a coloured edge:

```css
.maia-job-card.maia-status--failed {
  border-left: 4px solid var(--maia-status-color);
}
```


## Elasticsearch

`@maia/maia-elasticsearch`: the elasticsearch dashboard and its dialogs.

| Class | Element |
|---|---|
| `maia-elastic-indices` | The host of the elasticsearch dashboard |
| `maia-elastic-indices-summary` | The container of the tiles |
| `maia-elastic-indices-tile` | A tile with a number of indices. Those with a status filter by it, and the chosen one has `aria-pressed="true"` |
| `maia-elastic-indices-total` | The tile with the number of all indices, which has no status |
| `maia-elastic-indices-tile-count` | The number in a tile |
| `maia-elastic-indices-tile-label` | The name of the status in a tile |
| `maia-elastic-indices-filters` | The row with the filter field and the switch that hides system indices |
| `maia-elastic-indices-filter` | The filter field |
| `maia-elastic-indices-loading` | What is shown while the indices load |
| `maia-elastic-indices-error` | The message that they could not be loaded, with its button |
| `maia-elastic-indices-empty` | The message that no index matches the filter |
| `maia-elastic-indices-grid` | The container of the indices |
| `maia-elastic-index` | The host of one index |
| `maia-elastic-index-card` | Its card. It has the status class, which is `unknown` if Elasticsearch gives no health |
| `maia-elastic-index-header` | The top of the card |
| `maia-elastic-index-name` | The name of the index |
| `maia-elastic-index-status-dot` | The dot in the colour of the status, on a card or a tile |
| `maia-elastic-index-docs` | The line with the number of documents |
| `maia-elastic-index-docs-label` | Its label |
| `maia-elastic-index-docs-count` | The number |
| `maia-elastic-index-description` | The description of the index |
| `maia-elastic-index-active-badge` | The badge of the version that is in use |
| `maia-elastic-index-actions` | The container of the button of a card |
| `maia-elastic-index-create-dialog` | The host of the dialog that asks whether to create an index |
| `maia-elastic-index-activate-dialog` | The host of the dialog that asks whether to use a version of an index |
| `maia-elastic-index-dialog-name` | The name of the index in either of those |

The dialogs also have `maia-dialog`, `maia-submit-button` and `maia-cancel-button`, like generated dialogs.


## Jobs

`@maia/maia-jobs`: the jobs dashboard, the job history and their dialogs.

| Class | Element |
|---|---|
| `maia-jobs-dashboard` | The host of the jobs dashboard |
| `maia-jobs-toolbar` | The row with the status tiles and the link to the history |
| `maia-jobs-summary` | The container of the status tiles |
| `maia-jobs-tile` | A tile that filters the jobs by status. The chosen one has `aria-pressed="true"` |
| `maia-jobs-tile-count` | The number of jobs in a tile |
| `maia-jobs-tile-label` | The name of the status in a tile |
| `maia-jobs-filters` | The container of the filter fields of the dashboard or the history |
| `maia-jobs-filter` | One filter field |
| `maia-jobs-loading` | What is shown while the jobs or the history load |
| `maia-jobs-error` | The message that they could not be loaded, or that an execution was not abandoned, with its button |
| `maia-jobs-action-error` | Also on that message when an execution was not abandoned, so that it stays in view |
| `maia-jobs-empty` | The message that no job matches the filter |
| `maia-jobs-grid` | The container of the jobs |
| `maia-job-state` | The host of one job on the dashboard |
| `maia-job-execution` | The host of one execution in the history |
| `maia-job-card` | The card in either of those. It has the status class |
| `maia-job-card-header` | The top of a card |
| `maia-job-card-name` | The name of the job |
| `maia-job-status-dot` | The dot in the colour of the status, on a card or a tile |
| `maia-job-card-actions` | The container of the buttons of a card |
| `maia-job-description` | The description of a job |
| `maia-job-running` | The line for one execution that is running |
| `maia-job-idle` | The text that the job is not running |
| `maia-job-failures-toggle` | The button that shows or hides the recent failures |
| `maia-job-failures` | The list of recent failures |
| `maia-job-failure` | One of them |
| `maia-job-execution-meta` | Who started an execution, when, and how long it took |
| `maia-job-execution-error` | The error message of an execution that failed |
| `maia-job-history` | The host of the job history |
| `maia-job-history-header` | The row with the link to the dashboard |
| `maia-job-history-list` | The container of the executions |
| `maia-job-history-empty` | What is shown when no execution matches the filters |
| `maia-job-history-empty-message` | The message in it |
| `maia-run-job-dialog` | The host of the dialog that asks whether to run a job |
| `maia-run-job-name` | The name of the job in that dialog |
| `maia-abandon-job-dialog` | The host of the dialog that asks whether to abandon an execution |
| `maia-abandon-job-name` | The name of the job in that dialog |
| `maia-job-stacktrace-dialog` | The host of the dialog with the stacktrace of a failure |
| `maia-job-stacktrace` | The stacktrace |
| `maia-job-metrics-dialog` | The host of the dialog with the metrics of an execution |
| `maia-job-metrics-node` | The host of the metrics of one job. Those of its child jobs are nested in it |
| `maia-job-metrics-card` | The box around them |
| `maia-job-metrics-header` | The top of the box |
| `maia-job-metrics-toggle` | The button that shows or hides the child jobs |
| `maia-job-metrics-name` | The name of the job |
| `maia-job-metrics-totals` | The container of the total time and the number of runs |
| `maia-job-metrics-elapsed` | The total time |
| `maia-job-metrics-count` | The number of runs |
| `maia-job-metrics-stats` | The container of the timings |
| `maia-job-metrics-stat` | One timing, such as the median |
| `maia-job-metrics-stat-label` | Its label |
| `maia-job-metrics-values` | A row of context values, counters or ratios |
| `maia-job-metrics-values-label` | The label of the row |
| `maia-job-metrics-value` | One value |
| `maia-job-metrics-children` | The container of the child jobs |

The dialogs also have `maia-dialog`, and those that ask whether to run a job or abandon an execution have
`maia-submit-button` and `maia-cancel-button`, like generated dialogs. The button that abandons an execution has
`maia-danger-button` as well.


## Props

`@maia/maia-props`: the props dashboard and its dialogs.

| Class | Element |
|---|---|
| `maia-props-dashboard` | The host of the props dashboard |
| `maia-props-summary` | The container of the tiles |
| `maia-props-tile` | A tile with a number of properties. Those with a status filter by it, and the chosen ones have `aria-pressed="true"` |
| `maia-props-total` | The tile with the number of all properties, which has no status |
| `maia-props-tile-count` | The number in a tile |
| `maia-props-tile-label` | The name of the status in a tile |
| `maia-prop-status-dot` | The dot in the colour of the status, on a tile |
| `maia-props-toolbar` | The row with the filter field and the button that adds an override |
| `maia-props-filter` | The filter field |
| `maia-props-add-button` | The button that adds an override |
| `maia-props-action-error` | The message that an override could not be saved or removed, with its button |
| `maia-props-loading` | The spinner while the properties load |
| `maia-props-error` | The message that they could not be loaded, with its button |
| `maia-props-list` | The container of the properties |
| `maia-prop` | The host of one property |
| `maia-prop-card` | Its card. It has the class of the first status that applies: `overdue`, `redundant`, `overridden` or `default` |
| `maia-prop-accent` | The stripe in the colour of the status |
| `maia-prop-card-content` | The rest of the card |
| `maia-prop-card-header` | The top of the card |
| `maia-prop-identity` | The container of the name and values |
| `maia-prop-name` | The name of the property |
| `maia-prop-value-row` | The container of the value and the lock |
| `maia-prop-sensitive-icon` | The lock in front of a value that is hidden |
| `maia-prop-value` | The value |
| `maia-prop-environment-value` | The value of the environment, if there is an override |
| `maia-prop-badges` | The container of the badges |
| `maia-prop-badge` | A badge that names a status. It has the class of that status |
| `maia-prop-card-actions` | The container of the buttons of the card |
| `maia-prop-details` | The container of the facts about the property |
| `maia-prop-detail` | One fact, such as the source |
| `maia-prop-detail-label` | Its label |
| `maia-prop-detail-value` | Its value |
| `maia-prop-edit-dialog` | The host of the dialog that adds or changes an override |
| `maia-prop-remove-dialog` | The host of the dialog that removes an override |
| `maia-prop-history-dialog` | The host of the dialog with the history of a property |
| `maia-prop-history-table` | The table in it |

The dialogs also have `maia-dialog`, and those that change something have `maia-submit-button` and `maia-cancel-button`,
like generated dialogs. The button that removes an override has `maia-danger-button` as well.


## Toggles

`@maia/maia-toggles`: the toggles dashboard, its dialogs and the toggle history.

| Class | Element |
|---|---|
| `maia-toggles-dashboard` | The host of the toggles dashboard |
| `maia-toggles-summary` | The container of the tiles |
| `maia-toggles-tile` | A tile with a number of toggles. Those with a status filter by it, and the chosen ones have `aria-pressed="true"` |
| `maia-toggles-total` | The tile with the number of all toggles, which has no status |
| `maia-toggles-tile-count` | The number in a tile |
| `maia-toggles-tile-label` | The name of the status in a tile |
| `maia-toggle-status-dot` | The dot in the colour of the status, on a tile |
| `maia-toggles-filters` | The container of the filter field |
| `maia-toggles-filter` | The filter field |
| `maia-toggles-action-error` | The message that a change failed, with its button |
| `maia-toggles-loading` | The spinner while the toggles load |
| `maia-toggles-error` | The message that they could not be loaded, with its button |
| `maia-toggles-empty` | What is shown when the application has no toggles |
| `maia-toggles-empty-title` | The first line of it |
| `maia-toggles-list` | The container of the toggles |
| `maia-toggle` | The host of one toggle |
| `maia-toggle-card` | Its card. It has the status class: `overdue` if it is overdue, or else `enabled` or `disabled` |
| `maia-toggle-accent` | The stripe in the colour of the status |
| `maia-toggle-card-content` | The rest of the card |
| `maia-toggle-card-header` | The top of the card |
| `maia-toggle-identity` | The container of the name, description and strategies |
| `maia-toggle-name` | The name of the toggle |
| `maia-toggle-description` | Its description |
| `maia-toggle-strategies` | The container of its activation strategies |
| `maia-toggle-strategy` | One of them |
| `maia-toggle-badges` | The container of the badges |
| `maia-toggle-badge` | A badge that names a status. It has the class of that status |
| `maia-toggle-card-actions` | The container of the buttons of the card |
| `maia-toggle-details` | The container of the facts about the toggle |
| `maia-toggle-detail` | One fact, such as the contact |
| `maia-toggle-detail-label` | Its label |
| `maia-toggle-detail-value` | Its value |
| `maia-toggle-state-dialog` | The host of the dialog that enables or disables a toggle |
| `maia-danger-button` | The button of that dialog, when it disables the toggle. The Default stylesheet has no rule for it |
| `maia-toggle-strategies-dialog` | The host of the dialog with the activation strategies |
| `maia-toggle-strategies-intro` | The explanation at the top of it |
| `maia-toggle-strategy-row` | The box around one strategy |
| `maia-toggle-strategy-row-header` | The row with the choice of strategy and the button that removes it |
| `maia-toggle-strategy-select` | The choice of strategy |
| `maia-toggle-strategy-parameters` | The container of its parameters |
| `maia-toggle-history` | The host of the toggle history |
| `maia-toggle-history-title` | Its title |
| `maia-toggle-history-grid` | Its AG Grid. It has no height without the stylesheet |

The dialogs also have `maia-dialog`, `maia-submit-button` and `maia-cancel-button`, like generated dialogs.
