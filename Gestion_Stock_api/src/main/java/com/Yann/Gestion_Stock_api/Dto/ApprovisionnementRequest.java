package com.Yann.Gestion_Stock_api.Dto;

import java.util.List;

public record ApprovisionnementRequest(List<LigneApprovisionnementRequest> lignes) {
}
