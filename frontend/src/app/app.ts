import { Component, inject, signal, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App implements OnInit {

  private http = inject(HttpClient);

  status = signal('Connecting...');

  ngOnInit(): void {
    this.http.get<{ status: string }>(
      'http://localhost:8081/api/health'
    ).subscribe({
      next: response => this.status.set(response.status),
      error: () => this.status.set('Connection failed')
    });
  }
}
