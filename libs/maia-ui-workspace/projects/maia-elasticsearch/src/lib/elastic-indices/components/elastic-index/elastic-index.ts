import {Component, computed, input, output} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {deriveDisplayStatus, DisplayStatus} from '../../state/elastic-indices-filtering';
import {
  IndexStateResponseDto
} from '@app/gen-components/org/maiaframework/elasticsearch/index/model/IndexStateResponseDto';

@Component({
    imports: [MatButtonModule],
    selector: 'maia-elastic-index',
    host: {class: 'maia-elastic-index'},
    templateUrl: './elastic-index.html'
})
export class ElasticIndex {

    index = input.required<IndexStateResponseDto>();

    createIndex = output<IndexStateResponseDto>();
    setIndexVersionActive = output<IndexStateResponseDto>();

    status = computed<DisplayStatus | 'unknown'>(() => deriveDisplayStatus(this.index()) ?? 'unknown');

    hasHealthStatus = computed<boolean>(() => this.status() !== 'not-created' && this.status() !== 'unknown');

    documentCountDisplay = computed<string>(() => {
        const count = this.index().documentCount;
        return count === undefined || count === null ? '—' : count.toLocaleString();
    });

    onCreateIndex() {
        this.createIndex.emit(this.index());
    }

    onSetIndexVersionActive() {
        this.setIndexVersionActive.emit(this.index());
    }

}
